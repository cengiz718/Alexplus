package com.example.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.lifecycle.ProcessCameraProvider

enum class CameraLensCategory(val labelTr: String) {
    BACK("Arka"),
    FRONT("Ön"),
    EXTERNAL("Harici (USB/Cihaz)"),
    OTHER("Diğer")
}

data class DiscoveredCameraInfo(
    val cameraId: String,
    val displayName: String,
    val category: CameraLensCategory,
    val focalLengthMm: Float?,
    val hasFlash: Boolean,
    val hardwareLevelLabel: String,
    val isDefaultPrimary: Boolean = false
)

data class ExternalCameraDeviceInfo(
    val connected: Boolean,
    val deviceName: String,
    val vendorId: Int? = null,
    val productId: Int? = null,
    val usbDevice: UsbDevice? = null,
    val hasPermission: Boolean = false,
    val detailTr: String
)

/**
 * Universal camera discovery across phone, tablet, Android box, and external USB/Camera2 devices.
 * Prioritizes CameraX-verified, BACKWARD_COMPATIBLE RGB cameras so non-image depth/IR/ToF/vendor
 * sensors never appear as broken or corrupted preview feeds.
 */
object ExternalCameraAdapter {

    /**
     * Authoritative lens list directly from ProcessCameraProvider.availableCameraInfos.
     * Every returned camera is guaranteed to be openable by CameraX.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun discoverCameraXCompatibleCameras(
        provider: ProcessCameraProvider,
        context: Context,
        defaultBackId: String?,
        defaultFrontId: String?
    ): List<DiscoveredCameraInfo> {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        var backIndex = 0
        var frontIndex = 0
        var extIndex = 0

        val parsed = provider.availableCameraInfos.mapNotNull { info ->
            buildInfoFromCameraX(
                info = info,
                manager = manager,
                defaultBackId = defaultBackId,
                defaultFrontId = defaultFrontId,
                onBack = { ++backIndex },
                onFront = { ++frontIndex },
                onExt = { ++extIndex }
            )
        }

        // Remove duplicates by cameraId and order predictably:
        // External USB first, then default BACK primary, other BACK, default FRONT, other FRONT, OTHER.
        return parsed
            .distinctBy { it.cameraId }
            .sortedWith(
                compareBy<DiscoveredCameraInfo> {
                    when {
                        it.category == CameraLensCategory.EXTERNAL -> 0
                        it.category == CameraLensCategory.BACK && it.isDefaultPrimary -> 1
                        it.category == CameraLensCategory.BACK -> 2
                        it.category == CameraLensCategory.FRONT && it.isDefaultPrimary -> 3
                        it.category == CameraLensCategory.FRONT -> 4
                        else -> 5
                    }
                }.thenBy { it.cameraId }
            )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun buildInfoFromCameraX(
        info: CameraInfo,
        manager: CameraManager?,
        defaultBackId: String?,
        defaultFrontId: String?,
        onBack: () -> Int,
        onFront: () -> Int,
        onExt: () -> Int
    ): DiscoveredCameraInfo? {
        return runCatching {
            val cam2Info = Camera2CameraInfo.from(info)
            val id = cam2Info.cameraId
            val chars = manager?.getCameraCharacteristics(id)

            // Skip depth-only / IR / ToF / non-RGB virtual cameras that cause weird preview images
            if (chars != null) {
                val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                if (caps != null && !caps.contains(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE)) {
                    return null
                }
            }

            val facing = chars?.get(CameraCharacteristics.LENS_FACING) ?: when (info.lensFacing) {
                androidx.camera.core.CameraSelector.LENS_FACING_BACK -> CameraCharacteristics.LENS_FACING_BACK
                androidx.camera.core.CameraSelector.LENS_FACING_FRONT -> CameraCharacteristics.LENS_FACING_FRONT
                androidx.camera.core.CameraSelector.LENS_FACING_EXTERNAL -> CameraCharacteristics.LENS_FACING_EXTERNAL
                else -> -1
            }
            val focal = chars?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
            val flash = info.hasFlashUnit()
            val hwLevel = when (chars?.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL 3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                else -> "STANDART"
            }

            val isDefaultPrimary = (id == defaultBackId) || (id == defaultFrontId)
            val (category, label) = when (facing) {
                CameraCharacteristics.LENS_FACING_BACK -> {
                    val idx = onBack()
                    val name = when {
                        id == defaultBackId -> "Arka Ana Kamera"
                        focal != null && focal < 2.8f -> "Arka Geniş Açı"
                        focal != null && focal > 6.5f -> "Arka Telefoto / Makro"
                        else -> "Arka Kamera $idx"
                    }
                    CameraLensCategory.BACK to name
                }
                CameraCharacteristics.LENS_FACING_FRONT -> {
                    val idx = onFront()
                    val name = if (id == defaultFrontId || idx == 1) "Ön Kamera" else "Ön Kamera $idx"
                    CameraLensCategory.FRONT to name
                }
                CameraCharacteristics.LENS_FACING_EXTERNAL -> {
                    val idx = onExt()
                    CameraLensCategory.EXTERNAL to "Harici Kamera $idx (USB)"
                }
                else -> CameraLensCategory.OTHER to "Kamera #$id"
            }

            val focalText = if (focal != null && focal > 0f && category != CameraLensCategory.BACK || (focal != null && focal > 0f && id != defaultBackId)) {
                " • ${String.format("%.1f", focal)}mm"
            } else ""

            DiscoveredCameraInfo(
                cameraId = id,
                displayName = "$label$focalText",
                category = category,
                focalLengthMm = focal,
                hasFlash = flash,
                hardwareLevelLabel = hwLevel,
                isDefaultPrimary = isDefaultPrimary
            )
        }.getOrNull()
    }

    fun probeUsbMacroCamera(context: Context): ExternalCameraDeviceInfo {
        return runCatching {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
                ?: return ExternalCameraDeviceInfo(
                    connected = false,
                    deviceName = "USB Yöneticisi Yok",
                    detailTr = "Bu cihaz USB ana bilgisayar modunu desteklemiyor."
                )

            val uvcDevice = usbManager.deviceList.values.firstOrNull { device ->
                (0 until device.interfaceCount).any { idx ->
                    device.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_VIDEO
                }
            }

            if (uvcDevice != null) {
                val hasPerm = usbManager.hasPermission(uvcDevice)
                val label = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    uvcDevice.productName ?: "Harici UVC Kamera"
                } else {
                    "Harici UVC Kamera"
                }
                ExternalCameraDeviceInfo(
                    connected = true,
                    deviceName = label,
                    vendorId = uvcDevice.vendorId,
                    productId = uvcDevice.productId,
                    usbDevice = uvcDevice,
                    hasPermission = hasPerm,
                    detailTr = if (hasPerm) {
                        "USB izni verildi. Destekliyorsa üstteki listeden 'Harici' kamerayı seçin."
                    } else {
                        "UVC cihazı algılandı. Erişim için 'USB İzin İste' butonuna dokunun."
                    }
                )
            } else {
                ExternalCameraDeviceInfo(
                    connected = false,
                    deviceName = "Bağlı Harici USB Kamera Yok",
                    detailTr = "Harici USB/OTG kamera takıldığında otomatik algılanır."
                )
            }
        }.getOrElse {
            ExternalCameraDeviceInfo(
                connected = false,
                deviceName = "Algılanamadı",
                detailTr = "USB tarama hatası: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            )
        }
    }
}
