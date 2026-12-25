package com.example.ui.sessions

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.models.BodyZone
import com.example.data.models.SessionEntity
import com.example.data.repository.CustomerUiModel
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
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
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SessionsScreen(
    sessions: List<SessionEntity>,
    customers: List<CustomerUiModel>,
    filterCustomerId: Long,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onDeleteSession: (SessionEntity) -> Unit
) {
    val customerNames = remember(customers) { customers.associateBy({ it.id }, { it.fullName }) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(sessions, filterCustomerId, search, customerNames) {
        val q = search.trim().lowercase()
        sessions.filter { s ->
            val matchCust = filterCustomerId <= 0L || s.customerId == filterCustomerId
            val cName = customerNames[s.customerId].orEmpty().lowercase()
            val matchQuery = q.isEmpty() ||
                cName.contains(q) ||
                s.bodyZone.lowercase().contains(q) ||
                s.operatorName.lowercase().contains(q)
            matchCust && matchQuery
        }
    }

    ObsidianBackdrop {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            Column(modifier = Modifier.fillMaxSize()) {
                LuxuryTopBar(
                    title = "Seans Takibi",
                    subtitle = "${filtered.size} kayıt",
                    onBack = onBack
                )

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ChampagneGold) },
                    label = { Text("Müşteri, bölge veya operatör ara") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.EventNote,
                            title = "Seans Kaydı Yok",
                            message = if (customers.isEmpty()) {
                                "Önce bir müşteri oluşturun, ardından seans geçmişi ekleyin."
                            } else {
                                "Yeni seans ekleyerek önceki ve sonraki görüntüleri arşivleyebilirsiniz."
                            },
                            actionLabel = if (customers.isNotEmpty()) "Yeni Seans Ekle" else null,
                            onAction = if (customers.isNotEmpty()) onNewSession else null
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { s ->
                            val cName = customerNames[s.customerId] ?: "Bilinmeyen Müşteri"
                            Glass3DCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cName, style = MaterialTheme.typography.titleMedium, color = PlatinumBright)
                                        Text(
                                            text = "Seans #${s.sessionNumber} • ${s.bodyZone} • ${FormatUtils.formatDate(s.sessionDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChampagneGold
                                        )
                                        Text("Operatör: ${s.operatorName}", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                                    }
                                    IconButton(onClick = { onDeleteSession(s) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, "Seansı Sil", tint = StatusError)
                                    }
                                }
                                if (s.analysisNotes.isNotBlank() || s.operatorDescription.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = listOf(s.analysisNotes, s.operatorDescription).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PlatinumBright
                                    )
                                }
                                if (s.beforeImagePath != null || s.afterImagePath != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (s.beforeImagePath != null) StatusPill("ÖNCEKİ GÖRÜNTÜ", ChampagneGold)
                                        if (s.afterImagePath != null) StatusPill("SON GÖRÜNTÜ", OpticalSapphire)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = onNewSession,
                containerColor = ChampagneGoldBright,
                contentColor = ObsidianBlack,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("fab_add_session")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Yeni Seans")
            }
        }
    }
}

@Composable
fun NewSessionScreen(
    customers: List<CustomerUiModel>,
    preselectedCustomerId: Long,
    defaultOperatorName: String,
    onBack: () -> Unit,
    onSaveSession: (
        customerId: Long,
        bodyZone: String,
        operatorName: String,
        beforePath: String?,
        afterPath: String?,
        analysisNotes: String,
        description: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCustomer by remember(customers, preselectedCustomerId) {
        mutableStateOf(customers.firstOrNull { it.id == preselectedCustomerId } ?: customers.firstOrNull())
    }
    var custExpanded by remember { mutableStateOf(false) }
    var selectedZone by remember { mutableStateOf(BodyZone.LEG) }
    var zoneExpanded by remember { mutableStateOf(false) }
    var operatorName by remember { mutableStateOf(defaultOperatorName) }
    var analysisNotes by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var beforePath by remember { mutableStateOf<String?>(null) }
    var afterPath by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val beforePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            beforePath = FormatUtils.copyUriToInternalCapture(context, uri, "BEFORE")
        }
    }
    val afterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            afterPath = FormatUtils.copyUriToInternalCapture(context, uri, "AFTER")
        }
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "Yeni Seans Kaydı",
                subtitle = "Görüntü, bölge ve operatör bilgileri",
                onBack = onBack
            )

            if (customers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.EventNote,
                        title = "Önce Müşteri Ekleyin",
                        message = "Seans oluşturabilmek için en az bir kayıtlı müşteri bulunmalıdır.",
                        actionLabel = "Geri Dön",
                        onAction = onBack
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box {
                        Glass3DCard(
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp,
                            onClick = { custExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Müşteri *", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(
                                text = selectedCustomer?.let { "${it.fullName} (${it.customerCode})" } ?: "Seçiniz",
                                style = MaterialTheme.typography.bodyLarge,
                                color = PlatinumBright
                            )
                        }
                        DropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.fullName} (${c.customerCode})") },
                                    onClick = { selectedCustomer = c; custExpanded = false }
                                )
                            }
                        }
                    }

                    Box {
                        Glass3DCard(
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp,
                            onClick = { zoneExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("İşlem Bölgesi *", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(selectedZone.labelTr, style = MaterialTheme.typography.bodyLarge, color = PlatinumBright)
                        }
                        DropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
                            BodyZone.entries.forEach { z ->
                                DropdownMenuItem(
                                    text = { Text(z.labelTr) },
                                    onClick = { selectedZone = z; zoneExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = operatorName,
                        onValueChange = { operatorName = it },
                        label = { Text("Operatör") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = GlassBorderSubtle,
                            focusedTextColor = PlatinumBright,
                            unfocusedTextColor = PlatinumBright
                        )
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ImageSlotCard(
                            label = "Önceki Görüntü",
                            path = beforePath,
                            onPick = { beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        )
                        ImageSlotCard(
                            label = "Son Görüntü",
                            path = afterPath,
                            onPick = { afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = analysisNotes,
                        onValueChange = { analysisNotes = it },
                        label = { Text("Analiz Notları") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = GlassBorderSubtle,
                            focusedTextColor = PlatinumBright,
                            unfocusedTextColor = PlatinumBright
                        )
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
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

                    if (errorMsg != null) {
                        Text(errorMsg ?: "", style = MaterialTheme.typography.bodySmall, color = StatusError)
                    }

                    GoldPrimaryButton(
                        text = "Seansı Kaydet",
                        testTag = "session_save_button",
                        onClick = {
                            val cust = selectedCustomer
                            if (cust == null) {
                                errorMsg = "Lütfen bir müşteri seçin."
                                return@GoldPrimaryButton
                            }
                            onSaveSession(
                                cust.id,
                                selectedZone.labelTr,
                                operatorName,
                                beforePath,
                                afterPath,
                                analysisNotes,
                                description
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ImageSlotCard(
    label: String,
    path: String?,
    onPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBlack)
                .border(1.dp, if (path != null) GlassBorderGold else GlassBorderSubtle, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (path != null && File(path).exists()) {
                AsyncImage(
                    model = File(path),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = PlatinumMuted, modifier = Modifier.size(30.dp))
            }
        }
        OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(10.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = PlatinumBright, maxLines = 1)
        }
    }
}
