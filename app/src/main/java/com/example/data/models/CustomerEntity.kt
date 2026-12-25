package com.example.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["customerCode"], unique = true),
        Index(value = ["fullName"]),
        Index(value = ["createdAt"])
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerCode: String,
    val fullName: String,
    val phoneEncrypted: String,
    val phoneSearchHash: String,
    val phoneLastFour: String,
    val treatmentZones: String, // Comma-separated Turkish zone keys
    val operatorNotes: String = "",
    val kvkkApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
