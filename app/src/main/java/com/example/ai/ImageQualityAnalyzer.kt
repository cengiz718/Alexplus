package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

data class ImageQualityMetrics(
    val sharpnessScore: Int,         // 0..100 computed via discrete Laplacian variance
    val brightnessScore: Int,        // 0..100 computed via mean BT.601 luminance
    val contrastScore: Int,          // 0..100 computed via luminance std dev
    val visualEdgeDensityPct: Float, // Objective edge density inside ROI (NOT medical diagnosis)
    val qualityStatus: String,       // "YÜKSEK", "ORTA", "DÜŞÜK"
    val warnings: List<String>
)

/**
 * Computes genuine, deterministic pixel-level image quality metrics on a background dispatcher.
 * Never fabricates medical diagnoses or AI hair-count predictions.
 */
object ImageQualityAnalyzer {

    suspend fun analyzeFile(path: String): ImageQualityMetrics = withContext(Dispatchers.Default) {
        val bitmap = decodeScaledBitmap(path, maxDim = 512)
            ?: return@withContext ImageQualityMetrics(
                sharpnessScore = 0,
                brightnessScore = 0,
                contrastScore = 0,
                visualEdgeDensityPct = 0f,
                qualityStatus = "DÜŞÜK",
                warnings = listOf("Görüntü dosyası okunamadı.")
            )
        try {
            analyzeBitmap(bitmap)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    fun analyzeBitmap(bitmap: Bitmap): ImageQualityMetrics {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 8 || h < 8) {
            return ImageQualityMetrics(0, 0, 0, 0f, "DÜŞÜK", listOf("Görüntü çözünürlüğü çok düşük."))
        }

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        var sum = 0.0
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = 0.299f * r + 0.587f * g + 0.114f * b
            luma[i] = y
            sum += y
        }
        val mean = (sum / pixels.size).toFloat()

        var varianceSum = 0.0
        for (v in luma) {
            val d = v - mean
            varianceSum += d * d
        }
        val stdDev = sqrt(varianceSum / pixels.size).toFloat()

        // Discrete 4-neighbor Laplacian variance for sharpness
        var lapSum = 0.0
        var lapSqSum = 0.0
        var edgePixels = 0
        var count = 0
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val lap = 4f * luma[idx] - luma[idx - 1] - luma[idx + 1] - luma[idx - w] - luma[idx + w]
                lapSum += lap
                lapSqSum += lap * lap
                if (abs(lap) > 28f) edgePixels++
                count++
            }
        }
        val lapMean = if (count > 0) lapSum / count else 0.0
        val lapVar = if (count > 0) (lapSqSum / count) - (lapMean * lapMean) else 0.0

        val sharpnessScore = (lapVar / 9.0).toInt().coerceIn(0, 100)
        val brightnessScore = ((mean / 255f) * 100f).toInt().coerceIn(0, 100)
        val contrastScore = ((stdDev / 75f) * 100f).toInt().coerceIn(0, 100)
        val edgePct = if (count > 0) (edgePixels.toFloat() / count) * 100f else 0f

        val warnings = mutableListOf<String>()
        if (sharpnessScore < 35) warnings.add("Görüntü bulanık olabilir — odaklamayı tekrarlayın.")
        if (brightnessScore < 25) warnings.add("Işık yetersiz (düşük pozlama). Aydınlatmayı artırın.")
        if (brightnessScore > 85) warnings.add("Aşırı parlama tespit edildi. Işığı dengeleyin.")
        if (contrastScore < 25) warnings.add("Düşük kontrast — ayrıntı ayrımı sınırlı olabilir.")

        val qualityStatus = when {
            sharpnessScore >= 55 && brightnessScore in 30..80 && contrastScore >= 35 -> "YÜKSEK"
            sharpnessScore >= 30 && brightnessScore in 20..88 -> "ORTA"
            else -> "DÜŞÜK"
        }

        return ImageQualityMetrics(
            sharpnessScore = sharpnessScore,
            brightnessScore = brightnessScore,
            contrastScore = contrastScore,
            visualEdgeDensityPct = (edgePct * 10).toInt() / 10f,
            qualityStatus = qualityStatus,
            warnings = warnings
        )
    }

    private fun decodeScaledBitmap(path: String, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxOrig / sample > maxDim * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }
}
