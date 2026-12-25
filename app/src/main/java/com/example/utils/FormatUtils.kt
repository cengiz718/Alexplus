package com.example.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val trLocale = Locale("tr", "TR")

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("dd.MM.yyyy", trLocale).format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        return SimpleDateFormat("HH:mm", trLocale).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("dd.MM.yyyy HH:mm", trLocale).format(Date(millis))
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(trLocale, "%.1f KB", bytes / 1024f)
            else -> String.format(trLocale, "%.2f MB", bytes / (1024f * 1024f))
        }
    }

    fun createCaptureFile(context: Context, prefix: String = "APL"): File {
        val dir = File(context.filesDir, "captures").apply { if (!exists()) mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    }

    suspend fun copyUriToInternalCapture(context: Context, uri: Uri, prefix: String = "IMP"): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = createCaptureFile(context, prefix)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                target.absolutePath
            }.getOrNull()
        }
}
