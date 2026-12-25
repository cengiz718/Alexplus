package com.example.ui.hairanalysis

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiUiState
import com.example.ai.HairAiObservation
import com.example.ai.ImageQualityMetrics
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.AnalysisType
import com.example.data.models.BodyZone
import com.example.ui.components.GeminiActiveNotice
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.skinanalysis.QualityMetricsCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun HairAnalysisScreen(
    recentAnalyses: List<AnalysisRecordEntity>,
    initialImagePath: String?,
    defaultDistanceMm: Int,
    aiState: AiUiState<HairAiObservation>,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onRunAiAnalysis: (imagePath: String, bodyZone: String, distanceMm: Int, calibrationConfirmed: Boolean, operatorNote: String) -> Unit,
    onClearAiState: () -> Unit,
    onAnalyzeAndSave: (
        bodyZone: String,
        imagePath: String,
        calibrationConfirmed: Boolean,
        distanceMm: Int,
        roiDescription: String,
        operatorNote: String,
        modelLabel: String?,
        onResult: (ImageQualityMetrics) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imagePath by remember(initialImagePath) { mutableStateOf(initialImagePath) }
    var distanceMm by remember { mutableFloatStateOf(defaultDistanceMm.toFloat().coerceIn(10f, 150f)) }
    var calibrationConfirmed by remember { mutableStateOf(false) }
    var roiFraction by remember { mutableFloatStateOf(0.55f) }
    var note by remember { mutableStateOf("") }
    var metrics by remember { mutableStateOf<ImageQualityMetrics?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { z, p, _ ->
        zoom = (zoom * z).coerceIn(1f, 5f)
        if (zoom > 1f) pan += p else pan = Offset.Zero
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = FormatUtils.copyUriToInternalCapture(context, uri, "MACRO")
                if (copied != null) {
                    imagePath = copied
                    metrics = null
                    onClearAiState()
                }
            }
        }
    }

    val hairRecords = recentAnalyses.filter { it.analysisType == AnalysisType.HAIR_DENSITY.name }

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = "Kıl Yoğunluğu Analizi",
                subtitle = "Makro çekim • Kalibrasyon & karşılaştırma altyapısı",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GeminiActiveNotice(moduleTitle = "Makro Kıl Analiz Motoru")

                // Calibration Consistency Warning
                if (!calibrationConfirmed) {
                    Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Kamera mesafesi, ışık açısı ve ölçek kalibre edilmeden yapılan karşılaştırmalar güvenilir değildir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusWarning
                            )
                        }
                    }
                }

                // Macro Preview with resizable measurement ROI box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, GlassBorderGold, RoundedCornerShape(20.dp))
                ) {
                    if (imagePath != null && File(imagePath!!).exists()) {
                        AsyncImage(
                            model = File(imagePath!!),
                            contentDescription = "Makro Kıl Görüntüsü",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .transformable(transformState)
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = pan.x
                                    translationY = pan.y
                                }
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val boxW = size.width * roiFraction
                        val boxH = size.height * roiFraction
                        val left = (size.width - boxW) / 2f
                        val top = (size.height - boxH) / 2f
                        drawRect(
                            color = ChampagneGoldBright,
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(boxW, boxH),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        // Subtle corner ticks
                        val tick = 14.dp.toPx()
                        drawLine(OpticalSapphire, Offset(left, top + tick), Offset(left, top), 3f)
                        drawLine(OpticalSapphire, Offset(left, top), Offset(left + tick, top), 3f)
                        drawLine(OpticalSapphire, Offset(left + boxW - tick, top + boxH), Offset(left + boxW, top + boxH), 3f)
                        drawLine(OpticalSapphire, Offset(left + boxW, top + boxH - tick), Offset(left + boxW, top + boxH), 3f)
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = "MESAFE: ${distanceMm.toInt()} mm", color = OpticalSapphire)
                        StatusPill(
                            text = if (calibrationConfirmed) "KALİBRE" else "KALİBRASYON GEREKLİ",
                            color = if (calibrationConfirmed) StatusReady else StatusWarning
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Makro Çek", color = PlatinumBright)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = OpticalSapphire, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fotoğraf Seç", color = PlatinumBright)
                    }
                }

                Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text("Ölçüm Alanı ve Kalibrasyon", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Ölçüm Çerçevesi: %${(roiFraction * 100).toInt()}", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    Slider(
                        value = roiFraction,
                        onValueChange = { roiFraction = it },
                        valueRange = 0.25f..0.85f,
                        colors = SliderDefaults.colors(thumbColor = ChampagneGoldBright, activeTrackColor = ChampagneGold)
                    )
                    Text("Kamera Mesafesi: ${distanceMm.toInt()} mm", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    Slider(
                        value = distanceMm,
                        onValueChange = { distanceMm = it },
                        valueRange = 10f..150f,
                        colors = SliderDefaults.colors(thumbColor = OpticalSapphire, activeTrackColor = OpticalSapphire)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = calibrationConfirmed,
                            onCheckedChange = { calibrationConfirmed = it },
                            colors = CheckboxDefaults.colors(checkedColor = ChampagneGold)
                        )
                        Text(
                            text = "Sabit mesafe, ışık ve ölçek kalibrasyonunu doğruladım",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumBright
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Operatör Notu") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                val aiLoading = aiState is AiUiState.Loading
                val activeModelLabel = (aiState as? AiUiState.Success)?.data?.modelUsed

                GoldPrimaryButton(
                    text = if (aiLoading) "Makro Görüntü İnceleniyor..." else "Gemini 4 Hydrogen ile Makro Analiz",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = imagePath != null && !aiLoading,
                    testTag = "hair_gemini_analyze_button",
                    onClick = {
                        val path = imagePath ?: return@GoldPrimaryButton
                        onRunAiAnalysis(path, BodyZone.LEG.labelTr, distanceMm.toInt(), calibrationConfirmed, note)
                    }
                )

                when (aiState) {
                    is AiUiState.Loading -> {
                        Glass3DCard(goldAccent = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = ChampagneGoldBright, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                Text("Makro değerlendirme hazırlanıyor...", style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(text = "AI HATASI", color = StatusError)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = StatusError)
                        }
                    }
                    is AiUiState.Success -> {
                        val obs = aiState.data
                        Glass3DCard(goldAccent = true, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Makro Görsel Gözlem", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                                StatusPill(text = obs.modelUsed, color = StatusReady)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(text = obs.densityCategory, color = OpticalSapphire)
                                StatusPill(text = obs.thicknessImpression, color = ChampagneGoldBright)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(obs.summary, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(obs.calibrationWarning, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            if (obs.nextCaptureTips.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Çekim Önerileri", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                obs.nextCaptureTips.forEach { t ->
                                    Text("• $t", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(obs.safetyReminder, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                        }
                    }
                    else -> Unit
                }

                OutlinedButton(
                    enabled = imagePath != null && !isProcessing,
                    onClick = {
                        val path = imagePath ?: return@OutlinedButton
                        isProcessing = true
                        onAnalyzeAndSave(
                            BodyZone.LEG.labelTr,
                            path,
                            calibrationConfirmed,
                            distanceMm.toInt(),
                            "ROI %${(roiFraction * 100).toInt()} • ${distanceMm.toInt()} mm",
                            note,
                            activeModelLabel
                        ) { res ->
                            isProcessing = false
                            metrics = res
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hair_analyze_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isProcessing) "Kontrol Ediliyor..." else "Kaliteyi Ölç ve Kaydet",
                        color = ChampagneGoldBright
                    )
                }

                metrics?.let { m ->
                    QualityMetricsCard(m)
                    Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nesnel Kenar Yoğunluğu Göstergesi: %${m.visualEdgeDensityPct}",
                            style = MaterialTheme.typography.labelLarge,
                            color = OpticalSapphire
                        )
                        Text(
                            text = "Bu değer yalnızca piksel parlaklık geçiş oranıdır; kıl sayısı veya AI sonucu değildir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumMuted
                        )
                    }
                }

                // Date-based quality trend chart
                SectionHeader(title = "Tarih Bazlı Netlik Grafiği", trailing = "${hairRecords.size} kayıt")
                Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    if (hairRecords.size < 2) {
                        Text(
                            text = "Grafik oluşturmak için en az 2 makro kayıt gereklidir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumMuted
                        )
                    } else {
                        val ordered = hairRecords.sortedBy { it.createdAt }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val stepX = size.width / (ordered.size - 1).coerceAtLeast(1)
                            val path = Path()
                            ordered.forEachIndexed { idx, rec ->
                                val x = idx * stepX
                                val y = size.height - (rec.sharpnessScore / 100f) * size.height * 0.85f - 10f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(ChampagneGoldBright, radius = 4.dp.toPx(), center = Offset(x, y))
                            }
                            drawPath(path, color = OpticalSapphire, style = Stroke(width = 2.5.dp.toPx()))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
