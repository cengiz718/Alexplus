package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.ai.AiModelState
import com.example.ai.AiUiState
import com.example.ai.ComparisonAiObservation
import com.example.ai.GeminiAiService
import com.example.ai.HairAiObservation
import com.example.ai.ImageQualityAnalyzer
import com.example.ai.ImageQualityMetrics
import com.example.ai.SkinAiObservation
import com.example.camera.ExternalCameraAdapter
import com.example.camera.ExternalCameraDeviceInfo
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.AppNotificationEntity
import com.example.data.models.AuditLogEntity
import com.example.data.models.BodyZoneLogEntity
import com.example.data.models.ReportEntity
import com.example.data.models.SessionEntity
import com.example.data.repository.AppSettings
import com.example.data.repository.CustomerUiModel
import com.example.performance.DeviceHealthSnapshot
import com.example.performance.PerformanceMonitor
import com.example.security.SecurityCryptoManager
import com.example.ui.theme.AnimationSpeed
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ClickSoundStyle
import com.example.ui.theme.EffectLevel
import com.example.utils.PdfReportGenerator
import com.example.utils.PdfReportRequest
import com.example.voice.VoiceUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardStats(
    val totalCustomers: Int = 0,
    val todayCustomers: Int = 0,
    val totalSessions: Int = 0,
    val todaySessions: Int = 0,
    val totalAnalyses: Int = 0,
    val totalReports: Int = 0,
    val unreadNotifications: Int = 0
)

data class SystemStatusState(
    val skinModelState: AiModelState = AiModelState.PENDING,
    val hairModelState: AiModelState = AiModelState.PENDING,
    val bodyModelState: AiModelState = AiModelState.PENDING,
    val externalCamera: ExternalCameraDeviceInfo = ExternalCameraDeviceInfo(
        connected = false,
        deviceName = "Bağlı Harici Kamera Yok",
        detailTr = "Kontrol edilmedi."
    ),
    val isOnline: Boolean = false,
    val health: DeviceHealthSnapshot = DeviceHealthSnapshot(0, 0, 0, false, "Dengeli", "Android")
)

class MainViewModel(private val container: AppContainer) : ViewModel() {
    val repo = container.repository
    val prefs = container.preferencesManager
    val voiceAssistant = container.voiceAssistant
    val feedbackManager = container.feedbackManager
    private val geminiAi = container.geminiAiService

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .onEach { s ->
            feedbackManager.soundEnabled = s.soundEnabled
            feedbackManager.soundStyle = s.soundStyle
            feedbackManager.hapticEnabled = s.hapticEnabled
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppSettings()
        )

    val customers: StateFlow<List<CustomerUiModel>> = repo.allCustomers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val sessions: StateFlow<List<SessionEntity>> = repo.allSessions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val analyses: StateFlow<List<AnalysisRecordEntity>> = repo.allAnalyses.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val reports: StateFlow<List<ReportEntity>> = repo.allReports.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notifications: StateFlow<List<AppNotificationEntity>> = repo.notifications.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bodyZoneLogs: StateFlow<List<BodyZoneLogEntity>> = repo.bodyZoneLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.auditLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val voiceState: StateFlow<VoiceUiState> = voiceAssistant.state

    private val _customerSearchPrefill = MutableStateFlow("")
    val customerSearchPrefill: StateFlow<String> = _customerSearchPrefill.asStateFlow()

    val dashboardStats: StateFlow<DashboardStats> = combine(
        combine(repo.customerCount, repo.todayCustomerCount, repo.sessionCount) { c, tc, s -> Triple(c, tc, s) },
        combine(repo.todaySessionCount, repo.analysisCount, repo.reportCount) { ts, a, r -> Triple(ts, a, r) },
        repo.unreadNotificationCount
    ) { (c, tc, s), (ts, a, r), unread ->
        DashboardStats(c, tc, s, ts, a, r, unread)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _systemStatus = MutableStateFlow(SystemStatusState())
    val systemStatus: StateFlow<SystemStatusState> = _systemStatus.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Last captured photo path handed between Camera Center & Analysis modules
    private val _lastCapturedImagePath = MutableStateFlow<String?>(null)
    val lastCapturedImagePath: StateFlow<String?> = _lastCapturedImagePath.asStateFlow()

    // Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash-Lite fallback) UI states
    private val _skinAiState = MutableStateFlow<AiUiState<SkinAiObservation>>(AiUiState.Idle)
    val skinAiState: StateFlow<AiUiState<SkinAiObservation>> = _skinAiState.asStateFlow()

    private val _hairAiState = MutableStateFlow<AiUiState<HairAiObservation>>(AiUiState.Idle)
    val hairAiState: StateFlow<AiUiState<HairAiObservation>> = _hairAiState.asStateFlow()

    private val _comparisonAiState = MutableStateFlow<AiUiState<ComparisonAiObservation>>(AiUiState.Idle)
    val comparisonAiState: StateFlow<AiUiState<ComparisonAiObservation>> = _comparisonAiState.asStateFlow()

    private val _assistantAiState = MutableStateFlow<AiUiState<String>>(AiUiState.Idle)
    val assistantAiState: StateFlow<AiUiState<String>> = _assistantAiState.asStateFlow()

    init {
        viewModelScope.launch {
            val currentSettings = prefs.settingsFlow.first()
            repo.ensureInitialSystemNotices(currentSettings.seededInitialNotices)
            if (currentSettings.autoReduceEffects) {
                val health = PerformanceMonitor.captureSnapshot(container.applicationContext)
                if (health.isLowRamDevice && currentSettings.effectLevel != EffectLevel.LOW) {
                    prefs.updateEffectLevel(EffectLevel.LOW)
                }
            }
            refreshSystemStatus()
        }
    }

    fun refreshSystemStatus() {
        val ctx = container.applicationContext
        _systemStatus.value = SystemStatusState(
            skinModelState = container.modelRegistry.getSkinModelState(),
            hairModelState = container.modelRegistry.getHairDensityModelState(),
            bodyModelState = container.modelRegistry.getBodyRecognitionModelState(),
            externalCamera = ExternalCameraAdapter.probeUsbMacroCamera(ctx),
            isOnline = checkNetworkConnectivity(ctx),
            health = PerformanceMonitor.captureSnapshot(ctx)
        )
    }

    fun setLastCapturedImage(path: String?) {
        _lastCapturedImagePath.value = path
    }

    fun setCustomerSearchPrefill(query: String) {
        _customerSearchPrefill.value = query
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun verifyPin(pin: String): Boolean {
        val s = settings.value
        if (!s.appLockEnabled || s.pinHash.isBlank() || s.pinSalt.isBlank()) return true
        val computed = SecurityCryptoManager.hashPin(pin, s.pinSalt)
        return computed == s.pinHash
    }

    fun enablePinLock(pin: String) {
        viewModelScope.launch {
            val salt = SecurityCryptoManager.generateSalt()
            val hash = SecurityCryptoManager.hashPin(pin, salt)
            prefs.setPinAndLock(true, hash, salt)
            repo.logSystemEvent("Uygulama Kilidi Açıldı", "PBKDF2 tuzlu PIN kilidi etkinleştirildi.", "INFO")
            showToast("4 haneli PIN kilidi etkinleştirildi.")
        }
    }

    fun disablePinLock() {
        viewModelScope.launch {
            prefs.disableAppLock()
            repo.logSystemEvent("Uygulama Kilidi Kapatıldı", "Operatör tarafından devre dışı bırakıldı.", "WARN")
            showToast("Uygulama kilidi kapatıldı.")
        }
    }

    fun saveCustomer(
        editingId: Long,
        fullName: String,
        phone: String,
        zones: List<String>,
        notes: String,
        kvkkApproved: Boolean,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = if (editingId > 0L) {
                repo.updateCustomer(editingId, fullName, phone, zones, notes, kvkkApproved)
                showToast("Müşteri bilgileri güncellendi.")
                editingId
            } else {
                val created = repo.addCustomer(fullName, phone, zones, notes, kvkkApproved)
                showToast("Yeni müşteri güvenle kaydedildi.")
                created
            }
            onSaved(id)
        }
    }

    fun deleteCustomer(customerId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteCustomer(customerId)
            showToast("Müşteri kaydı KVKK talebiyle silindi.")
            onDone()
        }
    }

    fun saveSession(
        customerId: Long,
        bodyZone: String,
        operatorName: String,
        beforePath: String?,
        afterPath: String?,
        analysisNotes: String,
        operatorDescription: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repo.addSession(
                customerId = customerId,
                bodyZone = bodyZone,
                operatorName = operatorName,
                beforeImagePath = beforePath,
                afterImagePath = afterPath,
                analysisNotes = analysisNotes,
                operatorDescription = operatorDescription
            )
            showToast("Seans kaydı oluşturuldu.")
            onSaved()
        }
    }

    fun deleteSession(session: SessionEntity) {
        viewModelScope.launch {
            repo.deleteSession(session)
            showToast("Seans kaydı silindi.")
        }
    }

    fun analyzeAndSaveImage(
        customerId: Long?,
        analysisType: String,
        bodyZone: String,
        imagePath: String,
        calibrationConfirmed: Boolean,
        distanceMm: Int?,
        roiDescription: String,
        markersJson: String,
        operatorNote: String,
        aiModelLabel: String? = null,
        onResult: (ImageQualityMetrics) -> Unit
    ) {
        viewModelScope.launch {
            val metrics = ImageQualityAnalyzer.analyzeFile(imagePath)
            val engineStatus = aiModelLabel?.takeIf { it.isNotBlank() }?.uppercase()
                ?: GeminiAiService.PRIMARY_MODEL_LABEL.uppercase()
            val record = AnalysisRecordEntity(
                customerId = customerId,
                analysisType = analysisType,
                bodyZone = bodyZone,
                imagePath = imagePath,
                sharpnessScore = metrics.sharpnessScore,
                brightnessScore = metrics.brightnessScore,
                contrastScore = metrics.contrastScore,
                qualityStatus = metrics.qualityStatus,
                calibrationConfirmed = calibrationConfirmed,
                distanceMm = distanceMm,
                roiDescription = roiDescription,
                markersJson = markersJson,
                aiEngineStatus = engineStatus,
                operatorNote = operatorNote
            )
            repo.addAnalysisRecord(record)
            showToast("Görüntü kalitesi kaydedildi (AI: $engineStatus).")
            onResult(metrics)
        }
    }

    fun runSkinAiAnalysis(imagePath: String, bodyZone: String, operatorNote: String) {
        viewModelScope.launch {
            _skinAiState.value = AiUiState.Loading
            try {
                val obs = geminiAi.analyzeSkinImage(imagePath, bodyZone, operatorNote)
                _skinAiState.value = AiUiState.Success(obs)
                repo.logSystemEvent("Gemini Cilt Gözlemi", "Model: ${obs.modelUsed} • Bölge: $bodyZone", "INFO")
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Skin AI timed out", e)
                _skinAiState.value = AiUiState.Error("Yapay zekâ yanıtı zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Skin AI failed", e)
                _skinAiState.value = AiUiState.Error(formatAiError(e))
            }
        }
    }

    fun runHairAiAnalysis(
        imagePath: String,
        bodyZone: String,
        distanceMm: Int,
        calibrationConfirmed: Boolean,
        operatorNote: String
    ) {
        viewModelScope.launch {
            _hairAiState.value = AiUiState.Loading
            try {
                val obs = geminiAi.analyzeHairDensityImage(
                    imagePath = imagePath,
                    bodyZone = bodyZone,
                    distanceMm = distanceMm,
                    calibrationConfirmed = calibrationConfirmed,
                    operatorNote = operatorNote
                )
                _hairAiState.value = AiUiState.Success(obs)
                repo.logSystemEvent("Gemini Makro Gözlem", "Model: ${obs.modelUsed} • Mesafe: ${distanceMm}mm", "INFO")
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Hair AI timed out", e)
                _hairAiState.value = AiUiState.Error("Makro analiz zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Hair AI failed", e)
                _hairAiState.value = AiUiState.Error(formatAiError(e))
            }
        }
    }

    fun runComparisonAi(beforePath: String, afterPath: String, operatorNote: String) {
        viewModelScope.launch {
            _comparisonAiState.value = AiUiState.Loading
            try {
                val obs = geminiAi.compareImages(beforePath, afterPath, operatorNote)
                _comparisonAiState.value = AiUiState.Success(obs)
                repo.logSystemEvent("Gemini Karşılaştırma", "Model: ${obs.modelUsed}", "INFO")
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Comparison AI timed out", e)
                _comparisonAiState.value = AiUiState.Error("Karşılaştırma analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Comparison AI failed", e)
                _comparisonAiState.value = AiUiState.Error(formatAiError(e))
            }
        }
    }

    fun askAssistantAi(question: String, speakReply: Boolean) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        // Always enforce laser hardware safety gate before contacting AI.
        val lower = trimmed.lowercase()
        val blockedKeywords = listOf("lazeri aç", "atış yap", "enerji artır", "joule", "pulse", "soğutma", "acil durdur", "emniyet kilidi")
        if (blockedKeywords.any { it in lower }) {
            _assistantAiState.value = AiUiState.Error(
                "Güvenlik Engeli: ALEX PLUS LASER bağımsız yardımcı yazılımdır; lazer atışı, enerji, soğutma veya emniyet kilitleriyle ilgili komut veya ayar veremez."
            )
            return
        }
        viewModelScope.launch {
            _assistantAiState.value = AiUiState.Loading
            try {
                val res = geminiAi.askAssistantStreaming(trimmed) { partial ->
                    _assistantAiState.value = AiUiState.Streaming(partial)
                }
                _assistantAiState.value = AiUiState.Success(res.value)
                if (speakReply) {
                    voiceAssistant.speak(res.value.take(360))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Assistant AI timed out", e)
                _assistantAiState.value = AiUiState.Error("Asistan yanıtı zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Assistant AI failed", e)
                _assistantAiState.value = AiUiState.Error(formatAiError(e))
            }
        }
    }

    fun clearSkinAiState() { _skinAiState.value = AiUiState.Idle }
    fun clearHairAiState() { _hairAiState.value = AiUiState.Idle }
    fun clearComparisonAiState() { _comparisonAiState.value = AiUiState.Idle }
    fun clearAssistantAiState() { _assistantAiState.value = AiUiState.Idle }

    private fun formatAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                "Güvenlik doğrulaması (App Check) hatası: $raw"
            !checkNetworkConnectivity(container.applicationContext) ->
                "İnternet bağlantısı bulunamadı. Çevrimdışı piksel kalite ölçümü hâlâ kullanılabilir."
            raw.isNotBlank() -> "Yapay zekâ hatası: $raw"
            else -> "Yapay zekâ çağrısı tamamlanamadı."
        }
    }

    fun generatePdfReport(
        title: String,
        customer: CustomerUiModel?,
        bodyZone: String,
        operatorNote: String,
        beforeImagePath: String?,
        afterImagePath: String?,
        onDone: (ReportEntity?) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val relatedAnalyses = if (customer != null) {
                    analyses.value.filter { it.customerId == customer.id }
                } else {
                    analyses.value.take(1)
                }
                val res = PdfReportGenerator.generate(
                    context = container.applicationContext,
                    req = PdfReportRequest(
                        title = title.ifBlank { "Görüntü & Seans Raporu" },
                        clinicTitle = settings.value.clinicTitle,
                        customerName = customer?.fullName ?: "Genel Kayıt",
                        customerCode = customer?.customerCode ?: "GENEL",
                        bodyZone = bodyZone,
                        operatorName = settings.value.operatorName,
                        operatorNote = operatorNote,
                        beforeImagePath = beforeImagePath,
                        afterImagePath = afterImagePath,
                        analyses = relatedAnalyses
                    )
                )
                val entity = ReportEntity(
                    customerId = customer?.id,
                    customerNameSnapshot = customer?.fullName ?: "Genel Kayıt",
                    title = title.ifBlank { "Görüntü & Seans Raporu" },
                    bodyZone = bodyZone,
                    filePath = res.file.absolutePath,
                    fileSizeBytes = res.sizeBytes,
                    operatorNote = operatorNote,
                    beforeImagePath = beforeImagePath,
                    afterImagePath = afterImagePath
                )
                val id = repo.addReport(entity)
                showToast("PDF raporu oluşturuldu.")
                onDone(entity.copy(id = id))
            }.onFailure {
                repo.logSystemEvent("PDF Hatası", it.localizedMessage ?: "Bilinmeyen hata", "ERROR")
                showToast("PDF oluşturulamadı: ${it.localizedMessage ?: "Hata"}")
                onDone(null)
            }
        }
    }

    fun deleteReport(report: ReportEntity) {
        viewModelScope.launch {
            repo.deleteReport(report)
            showToast("Rapor silindi.")
        }
    }

    fun logBodyZoneSelection(customerId: Long?, zoneKey: String, zoneLabel: String, note: String) {
        viewModelScope.launch {
            repo.logBodyZoneSelection(customerId, zoneKey, zoneLabel, note)
            showToast("$zoneLabel bölgesi kaydedildi.")
        }
    }

    fun updateOperatorName(name: String) = viewModelScope.launch {
        prefs.updateOperatorName(name)
        showToast("Operatör adı kaydedildi.")
    }

    fun updateClinicTitle(title: String) = viewModelScope.launch {
        prefs.updateClinicTitle(title)
        showToast("Merkez adı kaydedildi.")
    }

    fun updateThemePreset(preset: AppThemePreset) = viewModelScope.launch {
        prefs.updateThemePreset(preset)
    }

    fun updateFontChoice(choice: AppFontChoice) = viewModelScope.launch {
        prefs.updateFontChoice(choice)
    }

    fun updateFontScale(scale: Float) = viewModelScope.launch {
        prefs.updateFontScale(scale)
    }

    fun updateBoldEmphasis(enabled: Boolean) = viewModelScope.launch {
        prefs.updateBoldEmphasis(enabled)
    }

    fun updateCornerStyle(style: CardCornerStyle) = viewModelScope.launch {
        prefs.updateCornerStyle(style)
    }

    fun updateEffectLevel(level: EffectLevel) = viewModelScope.launch {
        prefs.updateEffectLevel(level)
    }

    fun updateAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch {
        prefs.updateAnimationSpeed(speed)
    }

    fun updateParticlesEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateParticlesEnabled(enabled)
    }

    fun updateShimmerEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateShimmerEnabled(enabled)
    }

    fun updateSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateSoundEnabled(enabled)
    }

    fun updateSoundStyle(style: ClickSoundStyle) = viewModelScope.launch {
        prefs.updateSoundStyle(style)
        feedbackManager.previewSound(style)
    }

    fun updateHapticEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateHapticEnabled(enabled)
    }

    fun updateDisplayToggles(clock: Boolean? = null, safety: Boolean? = null, badges: Boolean? = null) =
        viewModelScope.launch {
            prefs.updateDisplayToggles(clock, safety, badges)
        }

    fun updateAutoReduceEffects(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAutoReduceEffects(enabled)
    }

    fun updateVoiceFeedback(enabled: Boolean) = viewModelScope.launch {
        prefs.updateVoiceFeedback(enabled)
    }

    fun updateCameraDefaults(back: Boolean, flash: Boolean, zoom: Float, grid: Boolean, distanceMm: Int) =
        viewModelScope.launch {
            prefs.updateCameraDefaults(back, flash, zoom, grid, distanceMm)
            showToast("Kamera ayarları güncellendi.")
        }

    fun markAllNotificationsRead() = viewModelScope.launch { repo.markAllNotificationsRead() }
    fun clearNotifications() = viewModelScope.launch { repo.clearNotifications() }
    fun clearAuditLogs() = viewModelScope.launch { repo.clearAuditLogs() }

    fun wipeAllData() = viewModelScope.launch {
        repo.wipeAllLocalData()
        showToast("Tüm yerel müşteri, seans, analiz ve rapor verileri silindi.")
    }

    private fun checkNetworkConnectivity(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    override fun onCleared() {
        super.onCleared()
        voiceAssistant.stopListening()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
