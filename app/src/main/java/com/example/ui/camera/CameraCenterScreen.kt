package com.example.ui.camera

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import android.view.Surface
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.CameraLensCategory
import com.example.camera.DiscoveredCameraInfo
import com.example.camera.ExternalCameraAdapter
import com.example.data.repository.AppSettings
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils
import com.example.utils.LocalFeedbackController
import java.io.File

private const val TAG = "CameraCenter"
private const val ACTION_USB_PERMISSION = "com.aistudio.alexpluslaser.USB_CAMERA_PERMISSION"

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraCenterScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onImageCaptured: (String) -> Unit,
    onNavigateSkinAnalysis: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalThemePalette.current
    val feedback = LocalFeedbackController.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostView = LocalView.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) onShowMessage("Kamera izni olmadan canlı görüntü alınamaz.")
    }

    // Fallback system camera intent (always works on any OEM or external camera app)
    var pendingSystemCaptureFile by remember { mutableStateOf<File?>(null) }
    val systemCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingSystemCaptureFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            onImageCaptured(file.absolutePath)
            onShowMessage("Sistem kamerasından fotoğraf kaydedildi.")
        }
    }

    var scanTick by remember { mutableIntStateOf(0) }
    var allCameras by remember { mutableStateOf<List<DiscoveredCameraInfo>>(emptyList()) }
    val externalCamInfo = remember(context, scanTick) { ExternalCameraAdapter.probeUsbMacroCamera(context) }

    var selectedCameraId by remember { mutableStateOf<String?>(null) }
    var activeBoundCameraId by remember { mutableStateOf<String?>(null) }
    val activeCameraInfo: DiscoveredCameraInfo? = allCameras.firstOrNull {
        it.cameraId == (activeBoundCameraId ?: selectedCameraId)
    } ?: allCameras.firstOrNull()

    // PERFORMANCE (SurfaceView) is the rock-solid default for real phones; COMPATIBLE (TextureView) is toggleable.
    var useCompatibleMode by remember { mutableStateOf(false) }
    var fitCenterScale by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(settings.gridOverlayEnabled) }
    var zoomRatio by remember { mutableFloatStateOf(settings.defaultZoomRatio.coerceAtLeast(1f)) }
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(4f) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    var previewOnlyMode by remember { mutableStateOf(false) }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var activePreviewView by remember { mutableStateOf<PreviewView?>(null) }

    // Safe one-time lifecycle release using cached provider reference (never blocks main thread with .get())
    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            cameraProviderRef = null
            cameraInstance = null
            imageCapture = null
        }
    }

    // Live USB camera hot-plug & permission receiver
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                        scanTick++
                        onShowMessage("Harici USB cihaz algılandı, kamera listesi yenilendi.")
                    }
                    UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                        scanTick++
                        onShowMessage("Harici USB cihaz bağlantısı kesildi.")
                    }
                    ACTION_USB_PERMISSION -> {
                        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        scanTick++
                        onShowMessage(
                            if (granted) "USB kamera izni onaylandı." else "USB kamera izni reddedildi."
                        )
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Observe PreviewView stream state so user sees honest loading vs live status
    DisposableEffect(activePreviewView, lifecycleOwner) {
        val pv = activePreviewView ?: return@DisposableEffect onDispose {}
        val observer = Observer<PreviewView.StreamState> { state ->
            isStreaming = (state == PreviewView.StreamState.STREAMING)
        }
        pv.previewStreamState.observe(lifecycleOwner, observer)
        onDispose { pv.previewStreamState.removeObserver(observer) }
    }

    // Observe real hardware zoom bounds once camera binds
    DisposableEffect(cameraInstance, lifecycleOwner) {
        val cam = cameraInstance ?: return@DisposableEffect onDispose {}
        val observer = Observer<androidx.camera.core.ZoomState> { zs ->
            if (zs != null) {
                minZoomRatio = zs.minZoomRatio.coerceAtLeast(0.5f)
                maxZoomRatio = zs.maxZoomRatio.coerceIn(minZoomRatio, 10f)
                zoomRatio = zs.zoomRatio.coerceIn(minZoomRatio, maxZoomRatio)
            }
        }
        cam.cameraInfo.zoomState.observe(lifecycleOwner, observer)
        onDispose { cam.cameraInfo.zoomState.removeObserver(observer) }
    }

    fun launchSystemCameraFallback() {
        runCatching {
            val file = FormatUtils.createCaptureFile(context, "SYS")
            pendingSystemCaptureFile = file
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            systemCameraLauncher.launch(uri)
        }.onFailure {
            onShowMessage("Sistem kamerası uygulaması başlatılamadı.")
        }
    }

    // Bind camera safely AFTER PreviewView is created & permission is granted
    LaunchedEffect(hasPermission, selectedCameraId, scanTick, activePreviewView, useCompatibleMode) {
        if (!hasPermission) return@LaunchedEffect
        val previewView = activePreviewView ?: return@LaunchedEffect

        var cancelled = false
        cameraError = null
        isStreaming = false
        previewOnlyMode = false

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (cancelled) return@addListener
            runCatching {
                val provider = providerFuture.get()
                cameraProviderRef = provider

                // Discover true primary camera IDs directly from CameraX
                val defaultBackId = runCatching {
                    CameraSelector.DEFAULT_BACK_CAMERA
                        .filter(provider.availableCameraInfos)
                        .firstOrNull()
                        ?.let { Camera2CameraInfo.from(it).cameraId }
                }.getOrNull()
                val defaultFrontId = runCatching {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                        .filter(provider.availableCameraInfos)
                        .firstOrNull()
                        ?.let { Camera2CameraInfo.from(it).cameraId }
                }.getOrNull()

                val discovered = ExternalCameraAdapter.discoverCameraXCompatibleCameras(
                    provider = provider,
                    context = context,
                    defaultBackId = defaultBackId,
                    defaultFrontId = defaultFrontId
                )
                allCameras = discovered

                // Choose valid camera ID: keep user's selection if still present, else default primary lens
                val targetId = selectedCameraId?.takeIf { id -> discovered.any { it.cameraId == id } }
                    ?: if (settings.defaultCameraBack) {
                        defaultBackId ?: discovered.firstOrNull { it.category == CameraLensCategory.BACK }?.cameraId
                    } else {
                        defaultFrontId ?: discovered.firstOrNull { it.category == CameraLensCategory.FRONT }?.cameraId
                    }
                    ?: discovered.firstOrNull()?.cameraId

                activeBoundCameraId = targetId

                val selector = when {
                    targetId != null -> {
                        CameraSelector.Builder()
                            .addCameraFilter { infos ->
                                val exact = infos.filter {
                                    runCatching { Camera2CameraInfo.from(it).cameraId == targetId }.getOrDefault(false)
                                }
                                exact.ifEmpty { infos.take(1) }
                            }
                            .build()
                    }
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> error("Bu cihazda kullanılabilir kamera bulunamadı.")
                }

                val rotation = hostView.display?.rotation ?: Surface.ROTATION_0
                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setTargetRotation(rotation)
                    .build()
                    .also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                val capture = ImageCapture.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(rotation)
                    .build()

                provider.unbindAll()

                val (cam, boundCapture) = try {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture) to capture
                } catch (comboErr: Exception) {
                    Log.w(TAG, "Combined Preview+ImageCapture rejected, falling back to Preview-only", comboErr)
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview) to null
                }

                cameraInstance = cam
                imageCapture = boundCapture
                previewOnlyMode = (boundCapture == null)
                torchEnabled = false

                // Apply safe zoom if user asked for > 1x and device supports it
                val zs = cam.cameraInfo.zoomState.value
                if (zs != null) {
                    minZoomRatio = zs.minZoomRatio.coerceAtLeast(0.5f)
                    maxZoomRatio = zs.maxZoomRatio.coerceIn(minZoomRatio, 10f)
                    val safeInitZoom = settings.defaultZoomRatio.coerceIn(minZoomRatio, maxZoomRatio)
                    if (safeInitZoom > 1.02f) {
                        runCatching { cam.cameraControl.setZoomRatio(safeInitZoom) }
                    }
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed to bind CameraX preview", err)
                cameraError = "Kamera açılamadı: ${err.localizedMessage ?: "Donanım uyumsuzluğu"}. Üstten farklı bir lens seçin, 'Mod' değiştirin veya Sistem Kamerası kullanın."
            }
        }, ContextCompat.getMainExecutor(context))

        // Cleanup flag if LaunchedEffect restarts quickly
        // (unbindAll happens inside the next listener or screen dispose)
        kotlinx.coroutines.suspendCancellableCoroutine<Unit> { cont ->
            cont.invokeOnCancellation { cancelled = true }
        }
    }

    LaunchedEffect(zoomRatio, cameraInstance) {
        val cam = cameraInstance ?: return@LaunchedEffect
        runCatching {
            cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(minZoomRatio, maxZoomRatio))
        }
    }

    LaunchedEffect(torchEnabled, cameraInstance) {
        val cam = cameraInstance ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = "Kamera Merkezi",
                subtitle = activeCameraInfo?.displayName ?: "Tüm kameralar",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            feedback?.playTap()
                            useCompatibleMode = !useCompatibleMode
                            onShowMessage(
                                if (useCompatibleMode) "Uyumlu görüntü modu (TextureView) açıldı."
                                else "Yüksek uyumluluk modu (SurfaceView) açıldı."
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (useCompatibleMode) palette.primary.copy(alpha = 0.24f) else palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, CircleShape)
                            .testTag("camera_render_mode_toggle")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            "Görüntü Modu",
                            tint = if (useCompatibleMode) palette.primaryBright else palette.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            feedback?.playTap()
                            scanTick++
                            onShowMessage("Kameralar yeniden tarandı.")
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, CircleShape)
                            .testTag("camera_rescan_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, "Kameraları Tara", tint = palette.tertiary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            feedback?.playTap()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, CircleShape)
                            .testTag("camera_settings_shortcut")
                    ) {
                        Icon(Icons.Rounded.Settings, "Kamera Ayarları", tint = palette.primary)
                    }
                }
            )

            // Universal verified CameraX lens selector
            if (allCameras.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    items(allCameras, key = { it.cameraId }) { cam ->
                        val active = cam.cameraId == activeCameraInfo?.cameraId
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) palette.primary.copy(alpha = 0.24f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (active) palette.primaryBright else palette.borderSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    feedback?.playTap()
                                    torchEnabled = false
                                    selectedCameraId = cam.cameraId
                                }
                                .testTag("camera_select_${cam.cameraId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (cam.category == CameraLensCategory.EXTERNAL) Icons.Rounded.Usb else Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = if (active) palette.primaryBright else palette.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = cam.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) palette.primaryBright else palette.onBackground,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Show USB UVC banner ONLY when an external USB camera is actually connected (saves phone screen height!)
            if (externalCamInfo.connected) {
                Glass3DCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 14.dp,
                    contentPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Usb, null, tint = StatusReady, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(externalCamInfo.deviceName, style = MaterialTheme.typography.labelLarge, color = palette.onBackground)
                                Text(externalCamInfo.detailTr, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                            }
                        }
                        if (!externalCamInfo.hasPermission && externalCamInfo.usbDevice != null) {
                            OutlinedButton(
                                onClick = {
                                    val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
                                    val pi = PendingIntent.getBroadcast(
                                        context,
                                        0,
                                        Intent(ACTION_USB_PERMISSION).setPackage(context.packageName),
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                                    )
                                    usbManager?.requestPermission(externalCamInfo.usbDevice, pi)
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("USB İzin İste", style = MaterialTheme.typography.bodySmall, color = palette.primaryBright)
                            }
                        } else {
                            StatusPill(text = "USB HAZIR", color = StatusReady)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (!hasPermission) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Kamera İzni Gerekli",
                        message = "Telefon veya harici cihaz kameralarını açmak için kamera iznini onaylayın.",
                        actionLabel = "Kamera İznini Ver",
                        onAction = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            } else if (cameraError != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Kamera Hatası",
                        message = cameraError ?: "Kamera açılamadı.",
                        actionLabel = "Sistem Kamerası ile Çek",
                        onAction = { launchSystemCameraFallback() }
                    )
                }
            } else {
                // Clean, spacious CameraX Preview (SurfaceView PERFORMANCE default for crisp phone rendering)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, palette.borderAccent, RoundedCornerShape(22.dp))
                        .background(Color.Black)
                        .pointerInput(cameraInstance, activePreviewView) {
                            detectTapGestures { offset ->
                                val cam = cameraInstance ?: return@detectTapGestures
                                val pv = activePreviewView ?: return@detectTapGestures
                                val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                runCatching {
                                    cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                                }
                            }
                        }
                ) {
                    key(useCompatibleMode) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    implementationMode = if (useCompatibleMode) {
                                        PreviewView.ImplementationMode.COMPATIBLE
                                    } else {
                                        PreviewView.ImplementationMode.PERFORMANCE
                                    }
                                    scaleType = if (fitCenterScale) {
                                        PreviewView.ScaleType.FIT_CENTER
                                    } else {
                                        PreviewView.ScaleType.FILL_CENTER
                                    }
                                    activePreviewView = this
                                }
                            },
                            update = { pv ->
                                pv.scaleType = if (fitCenterScale) {
                                    PreviewView.ScaleType.FIT_CENTER
                                } else {
                                    PreviewView.ScaleType.FILL_CENTER
                                }
                                if (activePreviewView !== pv) {
                                    activePreviewView = pv
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (!isStreaming) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = palette.primaryBright,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Kamera görüntüsü hazırlanıyor...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = palette.primary.copy(alpha = 0.28f)
                            drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                            drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                            drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                            drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = if (useCompatibleMode) "UYUMLU" else "CANLI",
                            color = if (isStreaming) StatusReady else StatusInfo
                        )
                        if (zoomRatio > 1.05f || zoomRatio < 0.95f) {
                            StatusPill(text = String.format("%.1fx", zoomRatio), color = palette.primaryBright)
                        }
                        if (previewOnlyMode) {
                            StatusPill(text = "SADECE ÖNİZLEME", color = StatusWarning)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    feedback?.playTap()
                                    fitCenterScale = !fitCenterScale
                                }
                                .testTag("camera_scale_toggle")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (fitCenterScale) "SIĞDIR" else "TAM EKRAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        if (lastSavedPath != null) {
                            StatusPill(text = "KAYDEDİLDİ", color = StatusReady)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Zoom, Shutter & Universal Controls
                Glass3DCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = 12.dp
                ) {
                    if (maxZoomRatio > minZoomRatio + 0.05f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Büyütme", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = zoomRatio.coerceIn(minZoomRatio, maxZoomRatio),
                                onValueChange = { zoomRatio = it },
                                valueRange = minZoomRatio..maxZoomRatio,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.primaryBright,
                                    activeTrackColor = palette.primary
                                )
                            )
                            Text(
                                text = String.format("%.1fx", zoomRatio),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryBright
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                if (cameraInstance?.cameraInfo?.hasFlashUnit() == true) {
                                    torchEnabled = !torchEnabled
                                } else {
                                    onShowMessage("Bu kamerada flaş/ışık desteği yok.")
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (torchEnabled) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("camera_flash_toggle")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Işık",
                                tint = if (torchEnabled) palette.primaryBright else palette.onBackground
                            )
                        }

                        IconButton(
                            enabled = !isCapturing,
                            onClick = {
                                feedback?.playConfirm()
                                val cap = imageCapture
                                if (cap == null) {
                                    launchSystemCameraFallback()
                                    return@IconButton
                                }
                                isCapturing = true
                                val outFile = FormatUtils.createCaptureFile(context, "CAM")
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                cap.takePicture(
                                    outputOptions,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            isCapturing = false
                                            lastSavedPath = outFile.absolutePath
                                            onImageCaptured(outFile.absolutePath)
                                            onShowMessage("Fotoğraf kaydedildi. Analiz ekranında açabilirsiniz.")
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isCapturing = false
                                            onShowMessage("Fotoğraf çekilemedi: ${exception.localizedMessage ?: "Sistem kamerası denenebilir."}")
                                        }
                                    }
                                )
                            },
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(palette.primaryBright)
                                .border(3.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                .testTag("camera_shutter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Fotoğraf Çek",
                                tint = Color.Black,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                if (allCameras.size > 1) {
                                    val idx = allCameras.indexOfFirst { it.cameraId == activeCameraInfo?.cameraId }
                                    val next = allCameras[(idx + 1) % allCameras.size]
                                    torchEnabled = false
                                    selectedCameraId = next.cameraId
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("camera_switch_button")
                        ) {
                            Icon(Icons.Rounded.Cameraswitch, "Sonraki Kamera", tint = palette.onBackground)
                        }

                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                showGrid = !showGrid
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (showGrid) palette.primary.copy(alpha = 0.2f) else palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("camera_grid_toggle")
                        ) {
                            Icon(
                                Icons.Rounded.GridOn,
                                "Kılavuz Izgarası",
                                tint = if (showGrid) palette.primaryBright else palette.onBackground
                            )
                        }

                        IconButton(
                            onClick = {
                                feedback?.playTap()
                                launchSystemCameraFallback()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                                .testTag("camera_system_fallback_button")
                        ) {
                            Icon(Icons.Rounded.Launch, "Sistem Kamerası", tint = palette.tertiary)
                        }
                    }

                    if (lastSavedPath != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = "Çekilen Görüntüyü Analiz Et",
                            onClick = onNavigateSkinAnalysis,
                            testTag = "camera_open_analysis_button"
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
