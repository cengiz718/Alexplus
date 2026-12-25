package com.example.ui.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.models.BodyZone
import com.example.data.models.ReportEntity
import com.example.data.repository.CustomerUiModel
import com.example.ui.components.EmptyStatePanel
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
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusError
import com.example.utils.FormatUtils
import com.example.utils.PdfReportGenerator
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportsScreen(
    reports: List<ReportEntity>,
    customers: List<CustomerUiModel>,
    onBack: () -> Unit,
    onGenerateReport: (
        title: String,
        customer: CustomerUiModel?,
        zone: String,
        note: String,
        beforePath: String?,
        afterPath: String?,
        onDone: (ReportEntity?) -> Unit
    ) -> Unit,
    onDeleteReport: (ReportEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("Analiz ve Seans Raporu") }
    var selectedCustomer by remember { mutableStateOf<CustomerUiModel?>(null) }
    var custMenu by remember { mutableStateOf(false) }
    var selectedZone by remember { mutableStateOf(BodyZone.FACE) }
    var zoneMenu by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var beforePath by remember { mutableStateOf<String?>(null) }
    var afterPath by remember { mutableStateOf<String?>(null) }
    var filterCustomerId by remember { mutableStateOf<Long?>(null) }
    var isGenerating by remember { mutableStateOf(false) }

    val beforePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { beforePath = FormatUtils.copyUriToInternalCapture(context, uri, "RPT_B") }
    }
    val afterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { afterPath = FormatUtils.copyUriToInternalCapture(context, uri, "RPT_A") }
    }

    val filteredReports = remember(reports, filterCustomerId) {
        if (filterCustomerId == null) reports else reports.filter { it.customerId == filterCustomerId }
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "PDF Rapor Merkezi",
                subtitle = "Markalı A4 PDF oluşturma ve paylaşım",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    Glass3DCard(goldAccent = true, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Text("Yeni PDF Raporu Oluştur", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Rapor Başlığı") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = PlatinumBright,
                                unfocusedTextColor = PlatinumBright
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                Glass3DCard(cornerRadius = 12.dp, contentPadding = 10.dp, onClick = { custMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Müşteri", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(selectedCustomer?.fullName ?: "Genel Kayıt", style = MaterialTheme.typography.bodySmall, color = PlatinumBright, maxLines = 1)
                                }
                                DropdownMenu(expanded = custMenu, onDismissRequest = { custMenu = false }) {
                                    DropdownMenuItem(text = { Text("Genel Kayıt") }, onClick = { selectedCustomer = null; custMenu = false })
                                    customers.forEach { c ->
                                        DropdownMenuItem(text = { Text(c.fullName) }, onClick = { selectedCustomer = c; custMenu = false })
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Glass3DCard(cornerRadius = 12.dp, contentPadding = 10.dp, onClick = { zoneMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Bölge", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(selectedZone.labelTr, style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                                }
                                DropdownMenu(expanded = zoneMenu, onDismissRequest = { zoneMenu = false }) {
                                    BodyZone.entries.forEach { z ->
                                        DropdownMenuItem(text = { Text(z.labelTr) }, onClick = { selectedZone = z; zoneMenu = false })
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (beforePath != null) "Önceki ✓" else "Önceki Foto", style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                            }
                            OutlinedButton(
                                onClick = { afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (afterPath != null) "Son ✓" else "Son Foto", style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Operatör Açıklaması") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = GlassBorderSubtle,
                                focusedTextColor = PlatinumBright,
                                unfocusedTextColor = PlatinumBright
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = if (isGenerating) "PDF Oluşturuluyor..." else "PDF Raporu Oluştur",
                            icon = Icons.Rounded.PictureAsPdf,
                            enabled = !isGenerating,
                            testTag = "generate_pdf_button",
                            onClick = {
                                isGenerating = true
                                onGenerateReport(title, selectedCustomer, selectedZone.labelTr, note, beforePath, afterPath) {
                                    isGenerating = false
                                }
                            }
                        )
                    }
                }

                item {
                    SectionHeader(title = "Oluşturulan Raporlar", trailing = "${filteredReports.size} PDF")
                }

                if (filteredReports.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.PictureAsPdf,
                            title = "Henüz Rapor Yok",
                            message = "Yukarıdaki formdan ALEX PLUS LASER logolu çevrimdışı PDF raporu oluşturabilirsiniz."
                        )
                    }
                } else {
                    items(filteredReports, key = { it.id }) { report ->
                        val file = File(report.filePath)
                        Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ChampagneGold.copy(alpha = 0.14f))
                                        .border(1.dp, GlassBorderGold, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, tint = ChampagneGoldBright)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(report.title, style = MaterialTheme.typography.titleSmall, color = PlatinumBright)
                                    Text(
                                        text = "${report.customerNameSnapshot} • ${report.bodyZone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneGold
                                    )
                                    Text(
                                        text = "${FormatUtils.formatDateTime(report.createdAt)} • ${FormatUtils.formatFileSize(report.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PlatinumMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (!file.exists()) {
                                            onShowMessage("PDF dosyası bulunamadı.")
                                            return@OutlinedButton
                                        }
                                        runCatching {
                                            context.startActivity(PdfReportGenerator.buildViewIntent(context, file))
                                        }.onFailure {
                                            onShowMessage("PDF görüntüleyici uygulama bulunamadı.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, tint = OpticalSapphire, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Aç", color = PlatinumBright)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!file.exists()) {
                                            onShowMessage("PDF dosyası bulunamadı.")
                                            return@OutlinedButton
                                        }
                                        runCatching {
                                            val share = PdfReportGenerator.buildShareIntent(context, file)
                                            context.startActivity(android.content.Intent.createChooser(share, "PDF Paylaş"))
                                        }.onFailure {
                                            onShowMessage("Paylaşım penceresi açılamadı.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Paylaş", color = PlatinumBright)
                                }
                                IconButton(onClick = { onDeleteReport(report) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, "Sil", tint = StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
