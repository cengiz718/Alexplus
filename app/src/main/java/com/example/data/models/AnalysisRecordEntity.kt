package com.example.data.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AnalysisType(val labelTr: String) {
    SKIN("Cilt Analizi"),
    HAIR_DENSITY("Kıl Yoğunluğu")
}

@Entity(
    tableName = "analyses",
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
        Index(value = ["createdAt"]),
        Index(value = ["analysisType"])
    ]
)
data class AnalysisRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long? = null,
    val analysisType: String, // SKIN or HAIR_DENSITY
    val bodyZone: String,
    val imagePath: String,
    val sharpnessScore: Int,       // 0..100 real Laplacian variance metric
    val brightnessScore: Int,      // 0..100 real luminance metric
    val contrastScore: Int,        // 0..100 real std-dev luminance metric
    val qualityStatus: String,     // YÜKSEK / ORTA / DÜŞÜK
    val calibrationConfirmed: Boolean = false,
    val distanceMm: Int? = null,
    val roiDescription: String = "",
    val markersJson: String = "[]", // Saved annotation markers on image
    val aiEngineStatus: String = "MODEL BEKLENİYOR", // Never fakes medical AI results
    val operatorNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
