package com.example.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["createdAt"])]
)
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val category: String, // GUVENLIK, KAMERA, AI, SISTEM, VERI
    val severity: String, // INFO, WARNING, READY
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "body_zone_logs",
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["createdAt"])
    ]
)
data class BodyZoneLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val bodyZoneKey: String,
    val bodyZoneLabel: String,
    val operatorNote: String = "",
    val detectionSource: String = "MANUEL SEÇİM",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val detail: String,
    val level: String = "INFO", // INFO, WARN, ERROR
    val createdAt: Long = System.currentTimeMillis()
)
