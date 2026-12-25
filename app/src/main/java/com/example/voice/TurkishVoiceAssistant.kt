package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceCommandAction(val labelTr: String) {
    SEARCH_CUSTOMER("Müşteri Ara"),
    ADD_CUSTOMER("Yeni Müşteri Ekle"),
    SHOW_TODAY("Bugünkü Kayıtları Göster"),
    OPEN_LATEST_REPORT("Son Raporu Aç"),
    OPEN_CAMERA("Kamera Merkezini Aç"),
    SHOW_SESSIONS("Seans Geçmişini Göster"),
    OPEN_ANALYSIS("Cilt Analiz Ekranını Aç"),
    OPEN_HAIR_ANALYSIS("Kıl Yoğunluğu Analizini Aç"),
    BLOCKED_LASER_SAFETY("Güvenlik Nedeniyle Engellendi"),
    UNKNOWN("Anlaşılamadı")
}

data class ParsedVoiceCommand(
    val rawTranscript: String,
    val action: VoiceCommandAction,
    val parameter: String = "",
    val confirmationMessageTr: String
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val isTtsReady: Boolean = false,
    val recognizerAvailable: Boolean = false,
    val statusTextTr: String = "Hazır • Komut vermek için mikrofona dokunun",
    val partialTranscript: String = "",
    val pendingCommand: ParsedVoiceCommand? = null,
    val lastError: String? = null
)

/**
 * Real Android SpeechRecognizer + TextToSpeech Turkish assistant.
 * Strictly blocks any laser control commands and always requires confirmation before acting.
 */
class TurkishVoiceAssistant(private val context: Context) {
    private val _state = MutableStateFlow(
        VoiceUiState(recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.language = Locale("tr", "TR")
                }
                _state.value = _state.value.copy(isTtsReady = ready)
            }
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                recognizerAvailable = false,
                lastError = "Bu cihazda Türkçe ses tanıma servisi bulunamadı. Aşağıdaki komut metin alanını veya hızlı komutları kullanabilirsiniz."
            )
            return
        }

        stopListening()

        runCatching {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialTranscript = "",
                        lastError = null,
                        statusTextTr = "Dinleniyor... Türkçe komutunuzu söyleyin."
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(
                        isListening = false,
                        statusTextTr = "Komut değerlendiriliyor..."
                    )
                }

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Ses kaydı hatası."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Komut anlaşılamadı. Lütfen tekrar deneyin."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Konuşma algılanmadı."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni verilmedi."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Çevrimiçi ses servisine erişilemedi. Metin komut girişini kullanabilirsiniz."
                        else -> "Ses tanıma geçici olarak kullanılamıyor."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        statusTextTr = "Hazır",
                        lastError = msg
                    )
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        processTranscript(text)
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            lastError = "Metin algılanamadı."
                        )
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                lastError = "Ses tanıma başlatılamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            )
        }
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false)
    }

    fun processTranscript(raw: String, speakConfirmation: Boolean = true) {
        val parsed = parseTurkishCommand(raw)
        _state.value = _state.value.copy(
            isListening = false,
            partialTranscript = raw,
            pendingCommand = parsed,
            lastError = null,
            statusTextTr = if (parsed.action == VoiceCommandAction.BLOCKED_LASER_SAFETY) {
                "Güvenlik uyarısı: İşlem engellendi."
            } else {
                "Onay bekleniyor."
            }
        )
        if (speakConfirmation) {
            speak(parsed.confirmationMessageTr)
        }
    }

    fun clearPendingCommand() {
        _state.value = _state.value.copy(
            pendingCommand = null,
            statusTextTr = "Hazır • Komut vermek için mikrofona dokunun"
        )
    }

    fun speak(message: String) {
        if (_state.value.isTtsReady) {
            runCatching {
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "alex_plus_tts_${System.currentTimeMillis()}")
            }
        }
    }

    fun release() {
        stopListening()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    companion object {
        fun parseTurkishCommand(raw: String): ParsedVoiceCommand {
            val lower = raw.trim().lowercase(Locale("tr", "TR"))

            // Hard safety block: voice assistant can NEVER control laser hardware
            val laserKeywords = listOf(
                "atış", "atis", "lazeri aç", "lazeri kapat", "lazeri başlat", "lazer başlat",
                "enerjiyi", "enerji artır", "enerji düşür", "pulse", "soğutma", "acil durdur",
                "emisyon", "güç artır", "güç düşür", "kilidi aç"
            )
            if (laserKeywords.any { lower.contains(it) }) {
                return ParsedVoiceCommand(
                    rawTranscript = raw,
                    action = VoiceCommandAction.BLOCKED_LASER_SAFETY,
                    confirmationMessageTr = "Güvenlik kuralı gereği sesli asistan lazer atışı, enerji, soğutma veya emniyet sistemlerini kontrol edemez."
                )
            }

            return when {
                lower.contains("yeni müşteri") || lower.contains("müşteri ekle") || lower.contains("kayıt ekle") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.ADD_CUSTOMER, "", "Yeni müşteri ekleme ekranı açılsın mı?")

                lower.contains("müşteri ara") || lower.contains("ara ") -> {
                    val query = raw.replace(Regex("(?i)(müşteri ara|ara)"), "").trim()
                    ParsedVoiceCommand(
                        raw,
                        VoiceCommandAction.SEARCH_CUSTOMER,
                        query,
                        if (query.isNotBlank()) "\"$query\" için müşteri araması yapılsın mı?" else "Müşteri listesi ve arama ekranı açılsın mı?"
                    )
                }

                lower.contains("bugünkü") || lower.contains("bugün") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.SHOW_TODAY, "", "Bugünkü kayıt ve seans özeti gösterilsin mi?")

                lower.contains("son rapor") || lower.contains("raporu aç") || lower.contains("rapor") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.OPEN_LATEST_REPORT, "", "PDF rapor merkezi / son rapor açılsın mı?")

                lower.contains("kamera") || lower.contains("fotoğraf") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.OPEN_CAMERA, "", "Kamera merkezi açılsın mı?")

                lower.contains("seans") || lower.contains("geçmiş") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.SHOW_SESSIONS, "", "Seans geçmişi açılsın mı?")

                lower.contains("kıl") || lower.contains("makro") || lower.contains("yoğunluk") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.OPEN_HAIR_ANALYSIS, "", "Kıl yoğunluğu analiz ekranı açılsın mı?")

                lower.contains("analiz") || lower.contains("cilt") ->
                    ParsedVoiceCommand(raw, VoiceCommandAction.OPEN_ANALYSIS, "", "Cilt analiz ekranı açılsın mı?")

                else -> ParsedVoiceCommand(
                    raw,
                    VoiceCommandAction.UNKNOWN,
                    "",
                    "\"$raw\" komutu tam olarak eşleştirilemedi. Lütfen desteklenen komutlardan birini seçin veya tekrar deneyin."
                )
            }
        }
    }
}
