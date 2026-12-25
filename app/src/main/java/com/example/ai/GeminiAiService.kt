package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "GeminiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Streaming(val text: String) : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

data class SkinAiObservation(
    val summary: String,
    val lightingNote: String,
    val surfaceNotes: List<String>,
    val captureTips: List<String>,
    val safetyReminder: String,
    val modelUsed: String
)

data class HairAiObservation(
    val summary: String,
    val densityCategory: String,
    val thicknessImpression: String,
    val calibrationWarning: String,
    val nextCaptureTips: List<String>,
    val safetyReminder: String,
    val modelUsed: String
)

data class ComparisonAiObservation(
    val summary: String,
    val consistencyCheck: String,
    val visualDifferences: List<String>,
    val cautionNote: String,
    val modelUsed: String
)

data class ModelPairResult<T>(
    val value: T,
    val modelUsed: String
)

/**
 * Firebase AI Logic (Gemini) service for ALEX PLUS LASER.
 * Primary: gemini-4-hydrogen (ThinkingLevel.LOW)
 * Automatic transient failover: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL)
 *
 * Uses zero API keys (App Check attested) and strictly avoids medical diagnosis
 * or laser hardware control recommendations.
 */
class GeminiAiService {
    companion object {
        const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
        const val PRIMARY_MODEL_LABEL = "Gemini 4 Hydrogen"
        const val FALLBACK_MODEL_LABEL = "Gemini 3.5 Flash-Lite"

        private val BASE_SAFETY_SYSTEM_INSTRUCTION = """
            Sen ALEX PLUS LASER bağımsız yardımcı Android yazılımının Türkçe görsel gözlem ve kullanım asistanısın.
            KRİTİK KURALLAR:
            1. Yalnızca Türkçe yanıt ver. Kısa, profesyonel ve net ol.
            2. ASLA tıbbi tanı koyma, hastalık adı belirtme, ilaç/tedavi önerme veya kesin tedavi başarısı garantisi verme.
            3. ASLA lazer cihazını kontrol etme, lazer atışı başlatma/durdurma, enerji/joule/pulse/soğutma ayarı önerme veya emniyet kilitlerine müdahale etme. Bu tür talepleri nazikçe reddet.
            4. Yalnızca görsel gözlem, aydınlatma/netlik/açı tutarlılığı, çekim kalitesi ve uygulama kullanımı hakkında nesnel bilgi ver.
        """.trimIndent()
    }

    private val skinSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Kısa ve tarafsız görsel cilt yüzeyi gözlemi (tıbbi tanı içermez)"),
            "lightingNote" to Schema.string(description = "Işık, parlama, gölge ve odak kalitesi değerlendirmesi"),
            "surfaceNotes" to Schema.array(
                items = Schema.string(),
                description = "Görüntüdeki genel görsel gözlemler (kızarıklık görünümü, parlaklık, homojenlik gibi tıbbi olmayan ifadeler)"
            ),
            "captureTips" to Schema.array(
                items = Schema.string(),
                description = "Bir sonraki çekimde kalite ve tutarlılık için 2-4 kısa öneri"
            ),
            "safetyReminder" to Schema.string(description = "Kısa tıbbi tanı değildir hatırlatması")
        )
    )

    private val hairSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Makro görüntüye göre tarafsız kıl dağılım gözlemi"),
            "densityCategory" to Schema.enumeration(
                values = listOf("Seyrek Görünüm", "Orta Görünüm", "Yoğun Görünüm", "Değerlendirilemedi"),
                description = "Görsel yoğunluk sınıfı (kesin tıbbi ölçüm değil)"
            ),
            "thicknessImpression" to Schema.enumeration(
                values = listOf("İnce Görünüm", "Orta Görünüm", "Kalın Görünüm", "Karışık", "Değerlendirilemedi"),
                description = "Görsel kalınlık izlenimi"
            ),
            "calibrationWarning" to Schema.string(description = "Mesafe, ölçek ve ışık tutarlılığı uyarısı"),
            "nextCaptureTips" to Schema.array(
                items = Schema.string(),
                description = "Daha tutarlı makro çekim için kısa öneriler"
            ),
            "safetyReminder" to Schema.string(description = "Kısa tıbbi tanı ve kesin sayım değildir uyarısı")
        )
    )

    private val comparisonSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "İki görüntü arasındaki tarafsız görsel karşılaştırma özeti"),
            "consistencyCheck" to Schema.string(description = "Açı, mesafe, kadraj ve ışık tutarlılığı değerlendirmesi"),
            "visualDifferences" to Schema.array(
                items = Schema.string(),
                description = "Sadece gözle görülen tarafsız görsel fark maddeleri"
            ),
            "cautionNote" to Schema.string(description = "Tek başına tedavi başarısı kanıtı olmadığına dair uyarı")
        )
    )

    private fun sharedSystemContent() = content {
        text(BASE_SAFETY_SYSTEM_INSTRUCTION)
    }

    private fun buildJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemContent(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemContent(),
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy models ensure Firebase.ai is only evaluated after App Check initialization.
    private val primarySkinModel by lazy { buildJsonModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW, skinSchema) }
    private val fallbackSkinModel by lazy { buildJsonModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL, skinSchema) }

    private val primaryHairModel by lazy { buildJsonModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW, hairSchema) }
    private val fallbackHairModel by lazy { buildJsonModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL, hairSchema) }

    private val primaryCompareModel by lazy { buildJsonModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW, comparisonSchema) }
    private val fallbackCompareModel by lazy { buildJsonModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL, comparisonSchema) }

    private val primaryAssistantModel by lazy { buildTextModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW) }
    private val fallbackAssistantModel by lazy { buildTextModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): ModelPairResult<T> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            return ModelPairResult(result, PRIMARY_MODEL_LABEL)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_ID) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_ID) hit transient error; falling back", e)
        }
        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        return ModelPairResult(fallbackResult, FALLBACK_MODEL_LABEL)
    }

    suspend fun analyzeSkinImage(
        imagePath: String,
        bodyZone: String,
        operatorNote: String
    ): SkinAiObservation {
        val bitmap = loadScaledBitmap(imagePath)
            ?: throw IllegalStateException("Görüntü dosyası okunamadı.")
        try {
            val prompt = content {
                image(bitmap)
                text(
                    "Bölge: $bodyZone. " +
                        (if (operatorNote.isNotBlank()) "Operatör notu: $operatorNote. " else "") +
                        "Bu cilt fotoğrafını yalnızca tıbbi olmayan görsel gözlem, aydınlatma/netlik ve sonraki çekim tutarlılığı açısından değerlendir. Kesin tanı koyma."
                )
            }
            val result = runWithFallback(primarySkinModel, fallbackSkinModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val raw = result.value
            if (raw.isBlank()) throw IllegalStateException("Yapay zekâ boş yanıt döndürdü.")
            val json = JSONObject(raw)
            return SkinAiObservation(
                summary = json.optString("summary", "Görsel gözlem tamamlandı."),
                lightingNote = json.optString("lightingNote", "Işık koşulu kontrol edildi."),
                surfaceNotes = json.optStringList("surfaceNotes"),
                captureTips = json.optStringList("captureTips"),
                safetyReminder = json.optString(
                    "safetyReminder",
                    "Bu çıktı tıbbi tanı değildir; yalnızca görsel gözlem desteği sunar."
                ),
                modelUsed = result.modelUsed
            )
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun analyzeHairDensityImage(
        imagePath: String,
        bodyZone: String,
        distanceMm: Int,
        calibrationConfirmed: Boolean,
        operatorNote: String
    ): HairAiObservation {
        val bitmap = loadScaledBitmap(imagePath)
            ?: throw IllegalStateException("Makro görüntü dosyası okunamadı.")
        try {
            val prompt = content {
                image(bitmap)
                text(
                    "Bölge: $bodyZone. Çekim mesafesi: ${distanceMm} mm. " +
                        "Kalibrasyon onayı: ${if (calibrationConfirmed) "Evet" else "Hayır"}. " +
                        (if (operatorNote.isNotBlank()) "Operatör notu: $operatorNote. " else "") +
                        "Bu makro görüntüyü kıl dağılımı ve kalınlık izlenimi açısından yalnızca nitel olarak değerlendir; kesin tıbbi sayım iddia etme."
                )
            }
            val result = runWithFallback(primaryHairModel, fallbackHairModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val raw = result.value
            if (raw.isBlank()) throw IllegalStateException("Yapay zekâ boş yanıt döndürdü.")
            val json = JSONObject(raw)
            return HairAiObservation(
                summary = json.optString("summary", "Makro gözlem tamamlandı."),
                densityCategory = json.optString("densityCategory", "Değerlendirilemedi"),
                thicknessImpression = json.optString("thicknessImpression", "Değerlendirilemedi"),
                calibrationWarning = json.optString(
                    "calibrationWarning",
                    "Farklı mesafe ve ışık koşullarında yapılan çekimler doğrudan karşılaştırılamaz."
                ),
                nextCaptureTips = json.optStringList("nextCaptureTips"),
                safetyReminder = json.optString(
                    "safetyReminder",
                    "Bu değerlendirme tıbbi tanı veya kesin kıl sayımı değildir."
                ),
                modelUsed = result.modelUsed
            )
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun compareImages(
        beforePath: String,
        afterPath: String,
        operatorNote: String
    ): ComparisonAiObservation {
        val beforeBmp = loadScaledBitmap(beforePath, maxDimension = 896)
            ?: throw IllegalStateException("Önceki görüntü okunamadı.")
        val afterBmp = loadScaledBitmap(afterPath, maxDimension = 896)
        if (afterBmp == null) {
            beforeBmp.recycle()
            throw IllegalStateException("Son görüntü okunamadı.")
        }
        try {
            val prompt = content {
                text("İlk görüntü: ÖNCEKİ. İkinci görüntü: SON.")
                image(beforeBmp)
                image(afterBmp)
                text(
                    (if (operatorNote.isNotBlank()) "Operatör notu: $operatorNote. " else "") +
                        "İki görüntüyü ışık, açı, kadraj tutarlılığı ve gözle görülür tarafsız farklar açısından karşılaştır. Tedavi başarısı iddiasında bulunma."
                )
            }
            val result = runWithFallback(primaryCompareModel, fallbackCompareModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val raw = result.value
            if (raw.isBlank()) throw IllegalStateException("Yapay zekâ boş yanıt döndürdü.")
            val json = JSONObject(raw)
            return ComparisonAiObservation(
                summary = json.optString("summary", "Görsel karşılaştırma tamamlandı."),
                consistencyCheck = json.optString("consistencyCheck", "Çekim tutarlılığı kontrol edildi."),
                visualDifferences = json.optStringList("visualDifferences"),
                cautionNote = json.optString(
                    "cautionNote",
                    "Görsel fark tek başına tedavi başarısı kanıtı olarak yorumlanamaz."
                ),
                modelUsed = result.modelUsed
            )
        } finally {
            beforeBmp.recycle()
            afterBmp.recycle()
        }
    }

    suspend fun askAssistantStreaming(
        question: String,
        onChunk: (String) -> Unit
    ): ModelPairResult<String> {
        val result = runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (result.value.isBlank()) {
            throw IllegalStateException("Yapay zekâ boş yanıt döndürdü.")
        }
        return result
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private suspend fun loadScaledBitmap(path: String, maxDimension: Int = 1024): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists() || file.length() == 0L) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(path, opts) ?: return@withContext null

            val rotationDeg = runCatching {
                when (
                    ExifInterface(path).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)

            val scaleRatio = (maxDimension.toFloat() / maxOf(decoded.width, decoded.height)).coerceAtMost(1f)
            if (rotationDeg == 0f && scaleRatio >= 0.99f) {
                return@withContext decoded
            }

            val matrix = Matrix().apply {
                if (scaleRatio < 0.99f) postScale(scaleRatio, scaleRatio)
                if (rotationDeg != 0f) postRotate(rotationDeg)
            }
            val transformed = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true
            )
            if (transformed != decoded) decoded.recycle()
            transformed
        }
}
