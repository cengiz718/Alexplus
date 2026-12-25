package com.example.ui.comparison

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.AiUiState
import com.example.ai.ComparisonAiObservation
import com.example.data.models.AnalysisRecordEntity
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurfaceElevated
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
fun ComparisonScreen(
    recentAnalyses: List<AnalysisRecordEntity>,
    aiState: AiUiState<ComparisonAiObservation>,
    onRunAiCompare: (beforePath: String, afterPath: String, operatorNote: String) -> Unit,
    onClearAiState: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var beforePath by remember { mutableStateOf(recentAnalyses.lastOrNull()?.imagePath) }
    var afterPath by remember { mutableStateOf(recentAnalyses.firstOrNull()?.imagePath) }
    var overlayMode by remember { mutableStateOf(false) }
    var overlayAlpha by remember { mutableFloatStateOf(0.5f) }
    var operatorNote by remember { mutableStateOf("") }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { z, p, _ ->
        scale = (scale * z).coerceIn(1f, 5f)
        if (scale > 1f) pan += p else pan = Offset.Zero
    }

    val pickBefore = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            beforePath = FormatUtils.copyUriToInternalCapture(context, uri, "CMP_BEFORE")
            onClearAiState()
        }
    }
    val pickAfter = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            afterPath = FormatUtils.copyUriToInternalCapture(context, uri, "CMP_AFTER")
            onClearAiState()
        }
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "Görüntü Karşılaştırma",
                subtitle = "Önce / Sonra analiz laboratuvarı",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarning.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Uyarı: İki görüntü arasındaki görsel fark tek başına tedavi başarısı olarak yorumlanamaz; çekim açısı, ışık ve mesafe tutarlı olmalıdır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                // Mode Switch (Side-by-Side vs Overlay)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeChip(
                        label = "Yan Yana",
                        icon = Icons.Rounded.ViewColumn,
                        selected = !overlayMode,
                        onClick = { overlayMode = false },
                        modifier = Modifier.weight(1f).testTag("compare_mode_side")
                    )
                    ModeChip(
                        label = "Üst Üste Bindir",
                        icon = Icons.Rounded.Layers,
                        selected = overlayMode,
                        onClick = { overlayMode = true },
                        modifier = Modifier.weight(1f).testTag("compare_mode_overlay")
                    )
                }

                if (!overlayMode) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabImageBox("ÖNCEKİ", beforePath, scale, pan, transformState, Modifier.weight(1f))
                        LabImageBox("SON", afterPath, scale, pan, transformState, Modifier.weight(1f))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianBlack)
                            .border(1.dp, GlassBorderGold, RoundedCornerShape(18.dp))
                            .transformable(transformState)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = pan.x
                                    translationY = pan.y
                                }
                        ) {
                            if (beforePath != null && File(beforePath!!).exists()) {
                                AsyncImage(
                                    model = File(beforePath!!),
                                    contentDescription = "Önceki Görüntü",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (afterPath != null && File(afterPath!!).exists()) {
                                AsyncImage(
                                    model = File(afterPath!!),
                                    contentDescription = "Son Görüntü",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().alpha(overlayAlpha)
                                )
                            }
                        }
                        StatusPill(
                            text = "ŞEFFAFLIK %${(overlayAlpha * 100).toInt()}",
                            color = ChampagneGoldBright,
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                        )
                    }
                    Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Text("Katman Geçişi (Önceki ↔ Son)", style = MaterialTheme.typography.labelSmall, color = PlatinumMuted)
                        Slider(
                            value = overlayAlpha,
                            onValueChange = { overlayAlpha = it },
                            colors = SliderDefaults.colors(thumbColor = ChampagneGoldBright, activeTrackColor = ChampagneGold)
                        )
                    }
                }

                // Image Pickers & Reset Zoom
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickBefore.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Önceki Seç", color = PlatinumBright)
                    }
                    OutlinedButton(
                        onClick = { pickAfter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = OpticalSapphire)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Son Seç", color = PlatinumBright)
                    }
                }

                if (scale > 1.05f) {
                    OutlinedButton(
                        onClick = { scale = 1f; pan = Offset.Zero },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Yakınlaştırmayı Sıfırla (${String.format("%.1fx", scale)})", color = ChampagneGoldBright)
                    }
                }

                OutlinedTextField(
                    value = operatorNote,
                    onValueChange = { operatorNote = it },
                    label = { Text("Karşılaştırma Gözlem Notu") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )
                val canCompare = beforePath != null && afterPath != null &&
                    File(beforePath!!).exists() && File(afterPath!!).exists()
                val aiLoading = aiState is AiUiState.Loading
                GoldPrimaryButton(
                    text = if (aiLoading) "Gemini 4 Hydrogen Karşılaştırıyor..." else "Gemini 4 Hydrogen ile Karşılaştır",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = canCompare && !aiLoading,
                    testTag = "compare_gemini_button",
                    onClick = {
                        val b = beforePath ?: return@GoldPrimaryButton
                        val a = afterPath ?: return@GoldPrimaryButton
                        onRunAiCompare(b, a, operatorNote)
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
                                Text("İki görüntü karşılaştırılıyor...", style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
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
                                Text("AI Görsel Karşılaştırma", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                                StatusPill(text = obs.modelUsed, color = StatusReady)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(obs.summary, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Tutarlılık: ${obs.consistencyCheck}", style = MaterialTheme.typography.bodySmall, color = OpticalSapphire)
                            if (obs.visualDifferences.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Gözlenen Görsel Farklar", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                obs.visualDifferences.forEach { d ->
                                    Text("• $d", style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(obs.cautionNote, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                        }
                    }
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ChampagneGold.copy(alpha = 0.22f) else GlassSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) ChampagneGoldBright else GlassBorderSubtle)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (selected) ChampagneGoldBright else PlatinumMuted)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) ChampagneGoldBright else PlatinumBright)
        }
    }
}

@Composable
private fun LabImageBox(
    label: String,
    path: String?,
    scale: Float,
    pan: Offset,
    transformState: androidx.compose.foundation.gestures.TransformableState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBlack)
            .border(1.dp, GlassBorderGold, RoundedCornerShape(16.dp))
            .transformable(transformState),
        contentAlignment = Alignment.Center
    ) {
        if (path != null && File(path).exists()) {
            AsyncImage(
                model = File(path),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = pan.x
                        translationY = pan.y
                    }
            )
        } else {
            Text("Görüntü Seçilmedi", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
        }
        StatusPill(
            text = label,
            color = if (label == "ÖNCEKİ") ChampagneGoldBright else OpticalSapphire,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
        )
    }
}
