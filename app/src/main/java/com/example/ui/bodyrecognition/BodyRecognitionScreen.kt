package com.example.ui.bodyrecognition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.models.BodyZone
import com.example.data.models.BodyZoneLogEntity
import com.example.data.repository.CustomerUiModel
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
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyRecognitionScreen(
    customers: List<CustomerUiModel>,
    zoneLogs: List<BodyZoneLogEntity>,
    onBack: () -> Unit,
    onSaveZoneSelection: (customerId: Long?, zoneKey: String, zoneLabel: String, note: String) -> Unit
) {
    var selectedZone by remember { mutableStateOf(BodyZone.FACE) }
    var selectedCustomer by remember { mutableStateOf<CustomerUiModel?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_body_silhouette)
    } else null

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = "Vücut Bölgesi Tanıma",
                subtitle = "Otomatik model yok • Manuel görsel seçim",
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
                    color = StatusWarning.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = "MODEL BEKLENİYOR", color = StatusWarning)
                        Text(
                            text = "Otomatik tanıma modeli yüklü olmadığından operatör seçimi kullanılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumMuted
                        )
                    }
                }

                // Interactive Anatomical Diagram with 11 selectable hotspot nodes
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ObsidianBlack)
                        .border(1.dp, GlassBorderGold, RoundedCornerShape(22.dp))
                ) {
                    val widthPx = constraints.maxWidth.toFloat()
                    val heightPx = constraints.maxHeight.toFloat()

                    AsyncImage(
                        model = R.drawable.img_body_silhouette,
                        contentDescription = "Vücut Bölgeleri Şeması",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatusPill(text = "ÖN GÖRÜNÜM", color = ChampagneGold)
                        StatusPill(text = "ARKA GÖRÜNÜM", color = OpticalSapphire)
                    }

                    BodyZone.entries.forEach { zone ->
                        val isSelected = zone == selectedZone
                        val px = (zone.frontX * widthPx).roundToInt()
                        val py = (zone.frontY * heightPx).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(px - 24, py - 24) }
                                .size(48.dp)
                                .clickable { selectedZone = zone }
                                .testTag("body_hotspot_${zone.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 22.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) ChampagneGoldBright.copy(alpha = 0.9f)
                                        else OpticalSapphire.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) ObsidianBlack else PlatinumBright,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBlack.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GlassBorderGold)
                    ) {
                        Text(
                            text = "Seçili Bölge: ${selectedZone.labelTr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGoldBright,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Chip Grid for Exact Quick Selection
                SectionHeader(title = "Bölge Seçim Listesi", trailing = "11 Bölge")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyZone.entries.forEach { zone ->
                        val active = zone == selectedZone
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) ChampagneGold.copy(alpha = 0.24f) else GlassSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) ChampagneGoldBright else GlassBorderSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedZone = zone }
                                .testTag("body_chip_${zone.key}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = zone.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) ChampagneGoldBright else PlatinumBright
                                )
                            }
                        }
                    }
                }

                // Customer Linking & Note
                Box {
                    Glass3DCard(
                        cornerRadius = 14.dp,
                        onClick = { menuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 12.dp
                    ) {
                        Text("İlişkilendirilecek Müşteri", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(
                            text = selectedCustomer?.let { "${it.fullName} (${it.customerCode})" } ?: "Müşteri seçin (Opsiyonel)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PlatinumBright
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Genel / Müşterisiz") },
                            onClick = { selectedCustomer = null; menuExpanded = false }
                        )
                        customers.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.fullName} (${c.customerCode})") },
                                onClick = { selectedCustomer = c; menuExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Bölge Notu") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                GoldPrimaryButton(
                    text = "${selectedZone.labelTr} Bölgesini Kaydet",
                    testTag = "body_save_zone_button",
                    onClick = {
                        onSaveZoneSelection(selectedCustomer?.id, selectedZone.key, selectedZone.labelTr, note)
                        note = ""
                    }
                )

                if (zoneLogs.isNotEmpty()) {
                    SectionHeader(title = "Son Bölge Kayıtları", trailing = "${zoneLogs.size} kayıt")
                    zoneLogs.take(6).forEach { log ->
                        Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.bodyZoneLabel, style = MaterialTheme.typography.titleSmall, color = PlatinumBright)
                                    Text(
                                        text = "${FormatUtils.formatDateTime(log.createdAt)} • ${log.detectionSource}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PlatinumMuted
                                    )
                                }
                                if (log.operatorNote.isNotBlank()) {
                                    Text(log.operatorNote, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
