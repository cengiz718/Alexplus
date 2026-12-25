package com.example.ai

import android.content.Context
import java.io.File

enum class AiModelState(val badgeTr: String, val detailTr: String) {
    PENDING(
        badgeTr = "MODEL BEKLENİYOR",
        detailTr = "Yerel .tflite / .onnx çıkarım modeli yüklü değil. Sahte analiz sonucu üretilmez."
    ),
    READY(
        badgeTr = "MODEL HAZIR",
        detailTr = "Doğrulanmış yerel model dosyası algılandı."
    )
}

interface SkinAnalysisModelAdapter {
    val modelName: String
    fun checkAvailability(): AiModelState
}

/**
 * Clean pluggable adapter inspecting app-private models/ directory for future TFLite or ONNX deployment.
 * Never claims a model is active unless a real model artifact is present.
 */
class LocalModelRegistry(private val context: Context) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }

    fun getSkinModelState(): AiModelState {
        val skinModel = File(modelsDir, "skin_analysis.tflite")
        val skinOnnx = File(modelsDir, "skin_analysis.onnx")
        return if ((skinModel.exists() && skinModel.length() > 0) || (skinOnnx.exists() && skinOnnx.length() > 0)) {
            AiModelState.READY
        } else {
            AiModelState.PENDING
        }
    }

    fun getHairDensityModelState(): AiModelState {
        val hairModel = File(modelsDir, "hair_density.tflite")
        val hairOnnx = File(modelsDir, "hair_density.onnx")
        return if ((hairModel.exists() && hairModel.length() > 0) || (hairOnnx.exists() && hairOnnx.length() > 0)) {
            AiModelState.READY
        } else {
            AiModelState.PENDING
        }
    }

    fun getBodyRecognitionModelState(): AiModelState {
        val bodyModel = File(modelsDir, "body_zone.tflite")
        return if (bodyModel.exists() && bodyModel.length() > 0) {
            AiModelState.READY
        } else {
            AiModelState.PENDING
        }
    }

    fun getModelsDirectoryPath(): String = modelsDir.absolutePath
}
