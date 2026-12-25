package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.models.AnalysisRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PdfReportRequest(
    val title: String,
    val clinicTitle: String,
    val customerName: String,
    val customerCode: String,
    val bodyZone: String,
    val operatorName: String,
    val operatorNote: String,
    val beforeImagePath: String? = null,
    val afterImagePath: String? = null,
    val analyses: List<AnalysisRecordEntity> = emptyList(),
    val dateMillis: Long = System.currentTimeMillis()
)

data class GeneratedPdfResult(
    val file: File,
    val sizeBytes: Long
)

/**
 * Generates branded A4 PDF reports strictly offline using android.graphics.pdf.PdfDocument.
 */
object PdfReportGenerator {

    suspend fun generate(context: Context, req: PdfReportRequest): GeneratedPdfResult =
        withContext(Dispatchers.IO) {
            val reportsDir = File(context.filesDir, "reports").apply { if (!exists()) mkdirs() }
            val safeSlug = req.customerCode.ifBlank { "GENEL" }.replace(Regex("[^A-Za-z0-9_-]"), "")
            val outFile = File(reportsDir, "ALEX_PLUS_${safeSlug}_${System.currentTimeMillis()}.pdf")

            val pageWidth = 595 // A4 pt at 72 dpi
            val pageHeight = 842
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawLuxuryReportPage(context, canvas, pageWidth, pageHeight, req)

            doc.finishPage(page)
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()

            GeneratedPdfResult(file = outFile, sizeBytes = outFile.length())
        }

    private fun drawLuxuryReportPage(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        req: PdfReportRequest
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#FFFFFF") }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Luxury Dark Header Banner
        val headerPaint = Paint().apply { color = Color.parseColor("#070C15") }
        canvas.drawRect(0f, 0f, w.toFloat(), 118f, headerPaint)

        val goldLine = Paint().apply {
            color = Color.parseColor("#D4AF6A")
            strokeWidth = 2.5f
        }
        canvas.drawLine(0f, 118f, w.toFloat(), 118f, goldLine)

        // Brand Logo Thumbnail
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_alex_plus_logo)
        }.getOrNull()
        if (logoBitmap != null) {
            val dest = RectF(28f, 20f, 162f, 96f)
            canvas.drawBitmap(logoBitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
            logoBitmap.recycle()
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8CA8C")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C8D1DC")
            textSize = 10f
        }
        canvas.drawText("ALEX PLUS LASER", 180f, 44f, titlePaint)
        canvas.drawText(req.clinicTitle, 180f, 64f, subPaint)
        canvas.drawText(
            "Tarih: ${FormatUtils.formatDateTime(req.dateMillis)}  •  Rapor: ${req.title}",
            180f,
            84f,
            subPaint
        )

        // Metadata Card
        val cardBg = Paint().apply { color = Color.parseColor("#F5F7FA") }
        val cardBorder = Paint().apply {
            color = Color.parseColor("#D4AF6A")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val infoRect = RectF(28f, 140f, w - 28f, 224f)
        canvas.drawRoundRect(infoRect, 10f, 10f, cardBg)
        canvas.drawRoundRect(infoRect, 10f, 10f, cardBorder)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546273")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1522")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        canvas.drawText("MÜŞTERİ", 44f, 162f, labelPaint)
        canvas.drawText("${req.customerName} (${req.customerCode.ifBlank { "—" }})", 44f, 178f, valuePaint)
        canvas.drawText("İŞLEM BÖLGESİ", 44f, 200f, labelPaint)
        canvas.drawText(req.bodyZone, 44f, 215f, valuePaint)

        canvas.drawText("OPERATÖR", 330f, 162f, labelPaint)
        canvas.drawText(req.operatorName, 330f, 178f, valuePaint)
        canvas.drawText("AI MOTORU DURUMU", 330f, 200f, labelPaint)
        canvas.drawText("MODEL BEKLENİYOR (Sahte sonuç yok)", 330f, 215f, valuePaint)

        // Before / After Images Section
        var cursorY = 248f
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A101B")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("GÖRÜNTÜ KARŞILAŞTIRMASI", 28f, cursorY, sectionTitle)
        cursorY += 12f

        val imgW = (w - 72f) / 2f
        val imgH = 175f
        drawImageBox(canvas, RectF(28f, cursorY, 28f + imgW, cursorY + imgH), "Önceki Görüntü", req.beforeImagePath)
        drawImageBox(canvas, RectF(44f + imgW, cursorY, 44f + imgW * 2, cursorY + imgH), "Son Görüntü", req.afterImagePath)
        cursorY += imgH + 28f

        // Real Image Quality Metrics Bar Chart
        canvas.drawText("GÖRÜNTÜ KALİTE METRİKLERİ (GERÇEK PİKSEL ÖLÇÜMÜ)", 28f, cursorY, sectionTitle)
        cursorY += 14f

        val latest = req.analyses.firstOrNull()
        val chartRect = RectF(28f, cursorY, w - 28f, cursorY + 110f)
        canvas.drawRoundRect(chartRect, 8f, 8f, cardBg)

        if (latest != null) {
            drawMetricBar(canvas, 46f, cursorY + 26f, w - 120f, "Netlik (Laplacian)", latest.sharpnessScore, "#2EC492")
            drawMetricBar(canvas, 46f, cursorY + 56f, w - 120f, "Aydınlatma (Luminance)", latest.brightnessScore, "#D4AF6A")
            drawMetricBar(canvas, 46f, cursorY + 86f, w - 120f, "Kontrast (Std. Sapma)", latest.contrastScore, "#42A5D5")
        } else {
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7787")
                textSize = 10.5f
            }
            canvas.drawText(
                "Bu rapora bağlı piksel kalite analizi henüz kaydedilmedi.",
                46f,
                cursorY + 60f,
                mutedPaint
            )
        }
        cursorY += 134f

        // Operator Notes
        canvas.drawText("OPERATÖR NOTLARI VE AÇIKLAMALAR", 28f, cursorY, sectionTitle)
        cursorY += 12f
        val noteRect = RectF(28f, cursorY, w - 28f, cursorY + 115f)
        canvas.drawRoundRect(noteRect, 8f, 8f, cardBg)
        canvas.drawRoundRect(noteRect, 8f, 8f, cardBorder)
        drawWrappedText(
            canvas,
            req.operatorNote.ifBlank { "Operatör notu eklenmedi." },
            44f,
            cursorY + 24f,
            w - 92f,
            valuePaint
        )

        // Footer Disclaimers (Safety + Non-Medical + Brand)
        val footerPaint = Paint().apply { color = Color.parseColor("#0A101B") }
        canvas.drawRect(0f, h - 68f, w.toFloat(), h.toFloat(), footerPaint)
        val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C8D1DC")
            textSize = 8.5f
        }
        canvas.drawText(
            "ÖNEMLİ UYARI: Bu rapor tıbbi tanı içermez. Görüntü farkı tek başına tedavi başarısı olarak yorumlanamaz.",
            28f,
            h - 42f,
            disclaimerPaint
        )
        canvas.drawText(
            "ALEX PLUS LASER bağımsız yardımcı yazılımıdır; lazer atışı, enerji, soğutma veya acil durdurma kontrolü yoktur.",
            28f,
            h - 24f,
            disclaimerPaint
        )
    }

    private fun drawImageBox(canvas: Canvas, rect: RectF, label: String, path: String?) {
        val boxBg = Paint().apply { color = Color.parseColor("#0E1522") }
        val border = Paint().apply {
            color = Color.parseColor("#C8D1DC")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 8f, 8f, boxBg)
        val bmp = path?.let { decodeSafeBitmap(it, 500) }
        if (bmp != null) {
            val inner = RectF(rect.left + 4f, rect.top + 4f, rect.right - 4f, rect.bottom - 22f)
            canvas.drawBitmap(bmp, null, inner, Paint(Paint.FILTER_BITMAP_FLAG))
            bmp.recycle()
        } else {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8B99AC")
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Görüntü Eklenmedi", rect.centerX(), rect.centerY(), emptyPaint)
        }
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8CA8C")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(label, rect.centerX(), rect.bottom - 7f, capPaint)
        canvas.drawRoundRect(rect, 8f, 8f, border)
    }

    private fun drawMetricBar(canvas: Canvas, x: Float, y: Float, maxW: Float, label: String, score: Int, hex: String) {
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2A3D")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$label  (%$score)", x, y - 6f, lblPaint)
        val track = Paint().apply { color = Color.parseColor("#DCE2EA") }
        val fill = Paint().apply { color = Color.parseColor(hex) }
        canvas.drawRoundRect(RectF(x, y, x + maxW, y + 10f), 5f, 5f, track)
        val w = (score.coerceIn(0, 100) / 100f) * maxW
        canvas.drawRoundRect(RectF(x, y, x + w, y + 10f), 5f, 5f, fill)
    }

    private fun drawWrappedText(canvas: Canvas, text: String, x: Float, startY: Float, maxWidth: Float, paint: Paint) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        val bounds = Rect()
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            paint.getTextBounds(candidate, 0, candidate.length, bounds)
            if (bounds.width() > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                y += 16f
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, x, y, paint)
    }

    private fun decodeSafeBitmap(path: String, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    fun buildShareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ALEX PLUS LASER Raporu")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildViewIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
