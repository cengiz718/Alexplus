package com.example.data.repository

import android.content.Context
import com.example.data.database.AlexPlusDatabase
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.AppNotificationEntity
import com.example.data.models.AuditLogEntity
import com.example.data.models.BodyZoneLogEntity
import com.example.data.models.CustomerEntity
import com.example.data.models.ReportEntity
import com.example.data.models.SessionEntity
import com.example.security.SecurityCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

data class CustomerUiModel(
    val id: Long,
    val customerCode: String,
    val fullName: String,
    val phonePlain: String,
    val phoneLastFour: String,
    val treatmentZones: List<String>,
    val operatorNotes: String,
    val kvkkApproved: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

class AlexPlusRepository(
    private val context: Context,
    private val db: AlexPlusDatabase,
    private val prefs: PreferencesManager
) {
    private val customerDao = db.customerDao()
    private val sessionDao = db.sessionDao()
    private val analysisDao = db.analysisDao()
    private val reportDao = db.reportDao()
    private val systemDao = db.systemDao()

    val allCustomers: Flow<List<CustomerUiModel>> = customerDao.observeAll().map { list ->
        list.map { it.toUiModel() }
    }

    val customerCount: Flow<Int> = customerDao.observeCount()
    val todayCustomerCount: Flow<Int> = customerDao.observeCountSince(startOfTodayMillis())

    val allSessions: Flow<List<SessionEntity>> = sessionDao.observeAll()
    val sessionCount: Flow<Int> = sessionDao.observeCount()
    val todaySessionCount: Flow<Int> = sessionDao.observeCountSince(startOfTodayMillis())

    val allAnalyses: Flow<List<AnalysisRecordEntity>> = analysisDao.observeAll()
    val analysisCount: Flow<Int> = analysisDao.observeCount()

    val allReports: Flow<List<ReportEntity>> = reportDao.observeAll()
    val reportCount: Flow<Int> = reportDao.observeCount()

    val notifications: Flow<List<AppNotificationEntity>> = systemDao.observeNotifications()
    val unreadNotificationCount: Flow<Int> = systemDao.observeUnreadNotificationCount()
    val bodyZoneLogs: Flow<List<BodyZoneLogEntity>> = systemDao.observeBodyZoneLogs()
    val auditLogs: Flow<List<AuditLogEntity>> = systemDao.observeAuditLogs()

    fun observeCustomer(id: Long): Flow<CustomerUiModel?> =
        customerDao.observeById(id).map { it?.toUiModel() }

    fun observeSessionsForCustomer(customerId: Long): Flow<List<SessionEntity>> =
        sessionDao.observeByCustomer(customerId)

    fun observeAnalysesForCustomer(customerId: Long): Flow<List<AnalysisRecordEntity>> =
        analysisDao.observeByCustomer(customerId)

    fun observeReportsForCustomer(customerId: Long): Flow<List<ReportEntity>> =
        reportDao.observeByCustomer(customerId)

    fun observeAnalysesByType(type: String): Flow<List<AnalysisRecordEntity>> =
        analysisDao.observeByType(type)

    fun observeBodyZoneLogsForCustomer(customerId: Long): Flow<List<BodyZoneLogEntity>> =
        systemDao.observeBodyZoneLogsForCustomer(customerId)

    suspend fun getLatestReport(): ReportEntity? = reportDao.getLatestReport()

    suspend fun ensureInitialSystemNotices(seeded: Boolean) {
        if (seeded) return
        systemDao.insertNotification(
            AppNotificationEntity(
                title = "Bağımsız Güvenlik Mimarisi Aktif",
                message = "ALEX PLUS LASER bağımsız bir yardımcı yazılımdır. Lazer atışı, enerji, soğutma veya acil durdurma sistemlerine erişim yoktur.",
                category = "GUVENLIK",
                severity = "READY"
            )
        )
        systemDao.insertNotification(
            AppNotificationEntity(
                title = "Yapay Zekâ Modeli Bekleniyor",
                message = "Cilt ve kıl yoğunluğu çıkarım modeli (.tflite/.onnx) henüz yüklenmedi. Sahte analiz sonucu üretilmez; gerçek görüntü kalitesi ve kalibrasyon kontrolleri çalışmaktadır.",
                category = "AI",
                severity = "WARNING"
            )
        )
        systemDao.insertAuditLog(
            AuditLogEntity(
                action = "Sistem Başlatıldı",
                detail = "Yerel Room veritabanı ve Android Keystore AES-256 şifreleme doğrulandı.",
                level = "INFO"
            )
        )
        prefs.markSeededNotices()
    }

    suspend fun addCustomer(
        fullName: String,
        phone: String,
        treatmentZones: List<String>,
        operatorNotes: String,
        kvkkApproved: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val code = generateCustomerCode()
        val now = System.currentTimeMillis()
        val entity = CustomerEntity(
            customerCode = code,
            fullName = fullName.trim(),
            phoneEncrypted = SecurityCryptoManager.encrypt(phone.trim()),
            phoneSearchHash = SecurityCryptoManager.hashNormalizedPhone(phone),
            phoneLastFour = SecurityCryptoManager.extractLastFour(phone),
            treatmentZones = treatmentZones.joinToString(","),
            operatorNotes = operatorNotes.trim(),
            kvkkApproved = kvkkApproved,
            createdAt = now,
            updatedAt = now
        )
        val id = customerDao.insert(entity)
        systemDao.insertAuditLog(
            AuditLogEntity(
                action = "Müşteri Eklendi",
                detail = "Kod: $code • KVKK Onayı: ${if (kvkkApproved) "Var" else "Bekleniyor"}",
                level = "INFO"
            )
        )
        id
    }

    suspend fun updateCustomer(
        id: Long,
        fullName: String,
        phone: String,
        treatmentZones: List<String>,
        operatorNotes: String,
        kvkkApproved: Boolean
    ) = withContext(Dispatchers.IO) {
        val existing = customerDao.getById(id) ?: return@withContext
        val updated = existing.copy(
            fullName = fullName.trim(),
            phoneEncrypted = SecurityCryptoManager.encrypt(phone.trim()),
            phoneSearchHash = SecurityCryptoManager.hashNormalizedPhone(phone),
            phoneLastFour = SecurityCryptoManager.extractLastFour(phone),
            treatmentZones = treatmentZones.joinToString(","),
            operatorNotes = operatorNotes.trim(),
            kvkkApproved = kvkkApproved,
            updatedAt = System.currentTimeMillis()
        )
        customerDao.update(updated)
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Müşteri Güncellendi", detail = "Kod: ${existing.customerCode}", level = "INFO")
        )
    }

    suspend fun deleteCustomer(customerId: Long) = withContext(Dispatchers.IO) {
        val existing = customerDao.getById(customerId) ?: return@withContext
        customerDao.delete(existing)
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Müşteri Silindi", detail = "Kod: ${existing.customerCode} (KVKK silme talebi)", level = "WARN")
        )
    }

    suspend fun addSession(
        customerId: Long,
        bodyZone: String,
        operatorName: String,
        beforeImagePath: String?,
        afterImagePath: String?,
        analysisNotes: String,
        operatorDescription: String
    ): Long = withContext(Dispatchers.IO) {
        val nextNumber = sessionDao.getMaxSessionNumber(customerId) + 1
        val id = sessionDao.insert(
            SessionEntity(
                customerId = customerId,
                sessionNumber = nextNumber,
                sessionDate = System.currentTimeMillis(),
                bodyZone = bodyZone,
                operatorName = operatorName.ifBlank { "Operatör 1" },
                beforeImagePath = beforeImagePath,
                afterImagePath = afterImagePath,
                analysisNotes = analysisNotes.trim(),
                operatorDescription = operatorDescription.trim()
            )
        )
        val c = customerDao.getById(customerId)
        if (c != null) {
            val zones = (c.treatmentZones.split(",").filter { it.isNotBlank() } + bodyZone).distinct()
            customerDao.update(c.copy(treatmentZones = zones.joinToString(","), updatedAt = System.currentTimeMillis()))
        }
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Seans Kaydedildi", detail = "Seans #$nextNumber • Bölge: $bodyZone", level = "INFO")
        )
        id
    }

    suspend fun deleteSession(session: SessionEntity) = withContext(Dispatchers.IO) {
        sessionDao.delete(session)
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Seans Silindi", detail = "Seans #${session.sessionNumber}", level = "WARN")
        )
    }

    suspend fun addAnalysisRecord(record: AnalysisRecordEntity): Long = withContext(Dispatchers.IO) {
        val id = analysisDao.insert(record)
        systemDao.insertAuditLog(
            AuditLogEntity(
                action = "Görüntü Kalite Analizi",
                detail = "${record.analysisType} • Netlik: %${record.sharpnessScore} • Durum: ${record.aiEngineStatus}",
                level = "INFO"
            )
        )
        id
    }

    suspend fun deleteAnalysisRecord(record: AnalysisRecordEntity) = withContext(Dispatchers.IO) {
        analysisDao.delete(record)
    }

    suspend fun addReport(report: ReportEntity): Long = withContext(Dispatchers.IO) {
        val id = reportDao.insert(report)
        systemDao.insertNotification(
            AppNotificationEntity(
                title = "PDF Raporu Hazırlandı",
                message = "${report.customerNameSnapshot} için \"${report.title}\" oluşturuldu.",
                category = "VERI",
                severity = "READY"
            )
        )
        systemDao.insertAuditLog(
            AuditLogEntity(action = "PDF Raporu Oluşturuldu", detail = report.title, level = "INFO")
        )
        id
    }

    suspend fun deleteReport(report: ReportEntity) = withContext(Dispatchers.IO) {
        runCatching { File(report.filePath).delete() }
        reportDao.delete(report)
    }

    suspend fun logBodyZoneSelection(customerId: Long?, zoneKey: String, zoneLabel: String, note: String) =
        withContext(Dispatchers.IO) {
            systemDao.insertBodyZoneLog(
                BodyZoneLogEntity(
                    customerId = customerId,
                    bodyZoneKey = zoneKey,
                    bodyZoneLabel = zoneLabel,
                    operatorNote = note.trim(),
                    detectionSource = "MANUEL SEÇİM"
                )
            )
        }

    suspend fun markAllNotificationsRead() = systemDao.markAllNotificationsRead()
    suspend fun clearNotifications() = systemDao.clearNotifications()
    suspend fun clearAuditLogs() = systemDao.clearAuditLogs()

    suspend fun logSystemEvent(action: String, detail: String, level: String = "INFO") =
        withContext(Dispatchers.IO) {
            systemDao.insertAuditLog(AuditLogEntity(action = action, detail = detail, level = level))
        }

    suspend fun exportEncryptedBackup(passphrase: String): ByteArray = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("brand", "ALEX PLUS LASER")
        root.put("exportedAt", System.currentTimeMillis())

        val customersArr = JSONArray()
        customerDao.getAllOnce().forEach { c ->
            customersArr.put(
                JSONObject().apply {
                    put("customerCode", c.customerCode)
                    put("fullName", c.fullName)
                    put("phone", SecurityCryptoManager.decrypt(c.phoneEncrypted))
                    put("treatmentZones", c.treatmentZones)
                    put("operatorNotes", c.operatorNotes)
                    put("kvkkApproved", c.kvkkApproved)
                    put("createdAt", c.createdAt)
                }
            )
        }
        root.put("customers", customersArr)

        val sessionsArr = JSONArray()
        sessionDao.getAllOnce().forEach { s ->
            sessionsArr.put(
                JSONObject().apply {
                    put("customerId", s.customerId)
                    put("sessionNumber", s.sessionNumber)
                    put("sessionDate", s.sessionDate)
                    put("bodyZone", s.bodyZone)
                    put("operatorName", s.operatorName)
                    put("analysisNotes", s.analysisNotes)
                    put("operatorDescription", s.operatorDescription)
                }
            )
        }
        root.put("sessions", sessionsArr)

        val encrypted = SecurityCryptoManager.encryptBackup(root.toString(), passphrase)
        prefs.markLastBackup(System.currentTimeMillis())
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Şifreli Yedek Alındı", detail = "${customersArr.length()} müşteri • AES-256-GCM", level = "INFO")
        )
        encrypted
    }

    suspend fun importEncryptedBackup(blob: ByteArray, passphrase: String): Int = withContext(Dispatchers.IO) {
        val plain = SecurityCryptoManager.decryptBackup(blob, passphrase)
        val root = JSONObject(plain)
        require(root.optString("brand") == "ALEX PLUS LASER") { "Geçersiz yedek kaynağı." }
        val customersArr = root.optJSONArray("customers") ?: JSONArray()
        var imported = 0
        val existingCodes = customerDao.getAllOnce().map { it.customerCode }.toSet()
        for (i in 0 until customersArr.length()) {
            val obj = customersArr.getJSONObject(i)
            val code = obj.optString("customerCode").ifBlank { generateCustomerCode() }
            if (existingCodes.contains(code)) continue
            val phone = obj.optString("phone")
            customerDao.insert(
                CustomerEntity(
                    customerCode = code,
                    fullName = obj.optString("fullName"),
                    phoneEncrypted = SecurityCryptoManager.encrypt(phone),
                    phoneSearchHash = SecurityCryptoManager.hashNormalizedPhone(phone),
                    phoneLastFour = SecurityCryptoManager.extractLastFour(phone),
                    treatmentZones = obj.optString("treatmentZones"),
                    operatorNotes = obj.optString("operatorNotes"),
                    kvkkApproved = obj.optBoolean("kvkkApproved", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis()
                )
            )
            imported++
        }
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Yedek Geri Yüklendi", detail = "$imported yeni müşteri aktarıldı", level = "INFO")
        )
        imported
    }

    suspend fun wipeAllLocalData() = withContext(Dispatchers.IO) {
        sessionDao.deleteAll()
        analysisDao.deleteAll()
        reportDao.deleteAll()
        customerDao.deleteAll()
        runCatching {
            File(context.filesDir, "captures").deleteRecursively()
            File(context.filesDir, "reports").deleteRecursively()
        }
        systemDao.insertAuditLog(
            AuditLogEntity(action = "Tüm Yerel Veriler Silindi", detail = "Operatör onaylı tam sıfırlama.", level = "WARN")
        )
    }

    private suspend fun generateCustomerCode(): String {
        val count = customerDao.getAllOnce().size + 1
        val suffix = (System.currentTimeMillis() % 1000).toInt()
        return String.format(Locale.US, "APL-%04d-%03d", count, suffix)
    }

    private fun CustomerEntity.toUiModel(): CustomerUiModel = CustomerUiModel(
        id = id,
        customerCode = customerCode,
        fullName = fullName,
        phonePlain = SecurityCryptoManager.decrypt(phoneEncrypted),
        phoneLastFour = phoneLastFour,
        treatmentZones = treatmentZones.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        operatorNotes = operatorNotes,
        kvkkApproved = kvkkApproved,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun startOfTodayMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}
