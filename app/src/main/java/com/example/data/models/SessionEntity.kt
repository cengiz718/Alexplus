package com.example.data.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["sessionDate"])
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val sessionNumber: Int,
    val sessionDate: Long = System.currentTimeMillis(),
    val bodyZone: String,
    val operatorName: String,
    val beforeImagePath: String? = null,
    val afterImagePath: String? = null,
    val analysisNotes: String = "",
    val operatorDescription: String = "",
    val linkedReportId: Long? = null
)
