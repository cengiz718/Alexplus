package com.example.data.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reports",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["createdAt"])
    ]
)
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val customerNameSnapshot: String,
    val title: String,
    val bodyZone: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val operatorNote: String = "",
    val beforeImagePath: String? = null,
    val afterImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
