package com.example.ui.skinanalysis

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiUiState
import com.example.ai.ImageQualityMetrics
import com.example.ai.SkinAiObservation
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.AnalysisType
import com.example.data.models.BodyZone
import com.example.data.repository.CustomerUiModel
import com.example.ui.components.GeminiActiveNotice
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Composable
fun SkinAnalysisScreen(
    customers: List<CustomerUiModel>,
    recentAnalyses: List<AnalysisRecordEntity>,
    initialImagePath: String?,
    aiState: AiUiState<SkinAiObservation>,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenComparison: () -> Unit,
    onRunAiAnalysis: (imagePath: String, bodyZone: String, operatorNote: String) -> Unit,
    onClearAiState: () -> Unit,
    onAnalyzeAndSave: (
        customerId: Long?,
        bodyZone: String,
        imagePath: String,
        roiDescription: String,
        markersJson: String,
        operatorNote: String,
        modelLabel: String?,
        onResult: (ImageQualityMetrics) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImagePath by remember(initialImagePath) { mutableStateOf(initialImagePath) }
    var selectedCustomer by remember { mutableStateOf<CustomerUiModel?>(null) }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    var selectedZone by remember { mutableStateOf(BodyZone.FACE) }
    var zoneMenuExpanded by remember { mutableStateOf(false) }
    var operatorNote by remember { mutableStateOf("") }
    var metricsResult by remember { mutableStateOf<ImageQualityMetrics?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val markers = remember { mutableStateListOf<Offset>() }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 4f)
        if (scale > 1f) pan += panChange else pan = Offset.Zero
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = FormatUtils.copyUriToInternalCapture(context, uri, "SKIN")
                if (copied != null) {
                    selectedImagePath = copied
                    markers.clear()
                    metricsResult = null
                    onClearAiState()
                    scale = 1f
                    pan = Offset.Zero
                }
            }
        }
    }

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = "Cilt Analizi",
                subtitle = "Tıbbi tanı vermez • Görüntü kalite incelemesi",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GeminiActiveNotice(moduleTitle = "Cilt Analiz Motoru")

                // Image Viewport with pinch-zoom & tap-to-mark annotation points
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, GlassBorderGold, RoundedCornerShape(20.dp))
                ) {
                    if (selectedImagePath != null && File(selectedImagePath!!).exists()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .transformable(transformState)
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        val normX = (offset.x / size.width).coerceIn(0f, 1f)
                                        val normY = (offset.y / size.height).coerceIn(0f, 1f)
                                        markers.add(Offset(normX, normY))
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = pan.x
                                    translationY = pan.y
                                }
                        ) {
                            AsyncImage(
                                model = File(selectedImagePath!!),
                                contentDescription = "Cilt Analiz Görüntüsü",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                markers.forEachIndexed { idx, pt ->
                                    val px = pt.x * size.width
                                    val py = pt.y * size.height
                                    drawCircle(
                                        color = ChampagneGoldBright.copy(alpha = 0.25f),
                                        radius = 18.dp.toPx(),
                                        center = Offset(px, py)
                                    )
                                    drawCircle(
                                        color = ChampagneGoldBright,
                                        radius = 18.dp.toPx(),
                                        center = Offset(px, py),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = OpticalSapphire,
                                        radius = 4.dp.toPx(),
                                        center = Offset(px, py)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(text = "İŞARET: ${markers.size}", color = ChampagneGoldBright)
                            if (scale > 1.05f) {
                                StatusPill(text = String.format("%.1fx", scale), color = OpticalSapphire)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                tint = ChampagneGold.copy(alpha = 0.6f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Görüntü seçin veya kameradan çekin",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlatinumMuted
                            )
                            Text(
                                text = "Dokunarak analiz noktası işaretleyebilirsiniz",
                                style = MaterialTheme.typography.bodySmall,
                                color = PlatinumMuted.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // Capture / Pick / Clear Markers Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCamera,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("skin_open_camera_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kamera", color = PlatinumBright)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("skin_pick_photo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = OpticalSapphire, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galeri", color = PlatinumBright)
                    }
                    OutlinedButton(
                        onClick = { markers.clear() },
                        enabled = markers.isNotEmpty(),
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, "İşaretleri Temizle", tint = PlatinumMuted, modifier = Modifier.size(18.dp))
                    }
                }

                // Customer & Body Zone Linking
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        Glass3DCard(
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp,
                            onClick = { customerMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Müşteri", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(
                                text = selectedCustomer?.fullName ?: "Seçilmedi (Opsiyonel)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlatinumBright,
                                maxLines = 1
                            )
                        }
                        DropdownMenu(expanded = customerMenuExpanded, onDismissRequest = { customerMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Bağlantısız") },
                                onClick = {
                                    selectedCustomer = null
                                    customerMenuExpanded = false
                                }
                            )
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.fullName} (${c.customerCode})") },
                                    onClick = {
                                        selectedCustomer = c
                                        customerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Glass3DCard(
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp,
                            onClick = { zoneMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bölge", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(selectedZone.labelTr, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                        }
                        DropdownMenu(expanded = zoneMenuExpanded, onDismissRequest = { zoneMenuExpanded = false }) {
                            BodyZone.entries.forEach { z ->
                                DropdownMenuItem(
                                    text = { Text(z.labelTr) },
                                    onClick = {
                                        selectedZone = z
                                        zoneMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = operatorNote,
                    onValueChange = { operatorNote = it },
                    label = { Text("Operatör Notu") },
                    placeholder = { Text("Gözlem, ışık koşulu veya not ekleyin...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedLabelColor = ChampagneGoldBright,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                val aiLoading = aiState is AiUiState.Loading
                val activeModelLabel = (aiState as? AiUiState.Success)?.data?.modelUsed

                GoldPrimaryButton(
                    text = if (aiLoading) "Gemini 4 Hydrogen İnceliyor..." else "Gemini 4 Hydrogen ile Görsel Analiz",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = selectedImagePath != null && !aiLoading,
                    testTag = "skin_gemini_analyze_button",
                    onClick = {
                        val path = selectedImagePath ?: return@GoldPrimaryButton
                        onRunAiAnalysis(path, selectedZone.labelTr, operatorNote)
                    }
                )
                Text(
                    text = "KVKK Notu: Seçilen görüntü yalnızca bu butona bastığınızda güvenli olarak Gemini AI servisine gönderilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PlatinumMuted
                )

                when (aiState) {
                    is AiUiState.Loading -> {
                        Glass3DCard(goldAccent = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ChampagneGoldBright,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Görsel gözlem hazırlanıyor (Gemini 4 Hydrogen)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PlatinumBright
                                )
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(text = "AI HATASI", color = StatusError)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = aiState.message, style = MaterialTheme.typography.bodySmall, color = StatusError)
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
                                Text("Yapay Zekâ Görsel Gözlemi", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                                StatusPill(text = obs.modelUsed, color = StatusReady)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(obs.summary, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Işık ve Odak: ${obs.lightingNote}", style = MaterialTheme.typography.bodySmall, color = OpticalSapphire)
                            if (obs.surfaceNotes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Yüzey Gözlemleri", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                obs.surfaceNotes.forEach { n ->
                                    Text("• $n", style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                                }
                            }
                            if (obs.captureTips.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Çekim Kalitesi Önerileri", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                obs.captureTips.forEach { t ->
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
                    enabled = selectedImagePath != null && !isProcessing,
                    onClick = {
                        val path = selectedImagePath ?: return@OutlinedButton
                        isProcessing = true
                        val arr = JSONArray()
                        markers.forEach { pt ->
                            arr.put(JSONObject().apply { put("x", pt.x); put("y", pt.y) })
                        }
                        onAnalyzeAndSave(
                            selectedCustomer?.id,
                            selectedZone.labelTr,
                            path,
                            "${markers.size} manuel işaret noktası",
                            arr.toString(),
                            operatorNote,
                            activeModelLabel
                        ) { res ->
                            isProcessing = false
                            metricsResult = res
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("skin_analyze_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isProcessing) "Kalite Ölçülüyor..." else "Piksel Kalitesini Ölç ve Kaydet",
                        color = ChampagneGoldBright
                    )
                }

                // Computed Real Quality Metrics Result Card
                metricsResult?.let { m ->
                    QualityMetricsCard(metrics = m)
                }

                OutlinedButton(
                    onClick = onOpenComparison,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Compare, null, tint = ChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Önceki Görüntülerle Karşılaştır", color = PlatinumBright)
                }

                // Recent Records
                val skinHistory = recentAnalyses.filter { it.analysisType == AnalysisType.SKIN.name }.take(5)
                if (skinHistory.isNotEmpty()) {
                    SectionHeader(title = "Son Cilt Analiz Kayıtları", trailing = "${skinHistory.size} kayıt")
                    skinHistory.forEach { rec ->
                        Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.bodyZone} • ${FormatUtils.formatDateTime(rec.createdAt)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PlatinumBright
                                    )
                                    Text(
                                        text = "Netlik %${rec.sharpnessScore} • Işık %${rec.brightnessScore} • Kontrast %${rec.contrastScore}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PlatinumMuted
                                    )
                                }
                                StatusPill(text = rec.qualityStatus, color = qualityColor(rec.qualityStatus))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun QualityMetricsCard(metrics: ImageQualityMetrics) {
    Glass3DCard(goldAccent = true, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Gerçek Görüntü Kalite Raporu",
                style = MaterialTheme.typography.titleMedium,
                color = ChampagneGoldBright
            )
            StatusPill(text = metrics.qualityStatus, color = qualityColor(metrics.qualityStatus))
        }
        Spacer(modifier = Modifier.height(10.dp))
        MetricProgressRow("Netlik (Laplacian Varyansı)", metrics.sharpnessScore, StatusReady)
        Spacer(modifier = Modifier.height(8.dp))
        MetricProgressRow("Aydınlatma (Parlaklık)", metrics.brightnessScore, ChampagneGoldBright)
        Spacer(modifier = Modifier.height(8.dp))
        MetricProgressRow("Kontrast (Std. Sapma)", metrics.contrastScore, OpticalSapphire)
        if (metrics.warnings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            metrics.warnings.forEach { w ->
                Text(text = "• $w", style = MaterialTheme.typography.bodySmall, color = StatusWarning)
            }
        }
    }
}

@Composable
private fun MetricProgressRow(label: String, value: Int, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
            Text("%$value", style = MaterialTheme.typography.labelMedium, color = PlatinumBright)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
    }
}

private fun qualityColor(status: String): Color = when (status) {
    "YÜKSEK" -> StatusReady
    "ORTA" -> StatusWarning
    else -> StatusError
}
