package com.example.ui.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.BodyZone
import com.example.data.models.ReportEntity
import com.example.data.models.SessionEntity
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
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils

private enum class CustomerSort(val labelTr: String) {
    NEWEST("En Yeni"),
    NAME_ASC("A-Z İsim"),
    NAME_DESC("Z-A İsim")
}

@Composable
fun CustomersListScreen(
    customers: List<CustomerUiModel>,
    sessions: List<SessionEntity>,
    initialQuery: String,
    onBack: () -> Unit,
    onAddCustomer: () -> Unit,
    onOpenDetail: (Long) -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var sortMode by remember { mutableStateOf(CustomerSort.NEWEST) }
    var filterKvkkOnly by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val sessionCountMap = remember(sessions) {
        sessions.groupingBy { it.customerId }.eachCount()
    }

    val filtered = remember(customers, query, sortMode, filterKvkkOnly) {
        val q = query.trim().lowercase()
        val base = customers.filter { c ->
            val matchesQuery = q.isEmpty() ||
                c.fullName.lowercase().contains(q) ||
                c.phonePlain.replace(" ", "").contains(q.replace(" ", "")) ||
                c.customerCode.lowercase().contains(q) ||
                c.treatmentZones.any { it.lowercase().contains(q) }
            val matchesKvkk = !filterKvkkOnly || c.kvkkApproved
            matchesQuery && matchesKvkk
        }
        when (sortMode) {
            CustomerSort.NEWEST -> base.sortedByDescending { it.updatedAt }
            CustomerSort.NAME_ASC -> base.sortedBy { it.fullName.lowercase() }
            CustomerSort.NAME_DESC -> base.sortedByDescending { it.fullName.lowercase() }
        }
    }

    ObsidianBackdrop {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            Column(modifier = Modifier.fillMaxSize()) {
                LuxuryTopBar(
                    title = "Müşteri Yönetimi",
                    subtitle = "${customers.size} kayıtlı müşteri (AES-256 Şifreli)",
                    onBack = onBack,
                    actions = {
                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(GlassSurfaceElevated)
                                    .border(1.dp, GlassBorderSubtle, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Sort, "Sırala", tint = ChampagneGold)
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                CustomerSort.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.labelTr) },
                                        onClick = {
                                            sortMode = mode
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )

                // Search Bar + KVKK Filter
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ChampagneGold) },
                        label = { Text("İsim, telefon veya müşteri no ara") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = GlassBorderSubtle,
                            focusedTextColor = PlatinumBright,
                            unfocusedTextColor = PlatinumBright
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (filterKvkkOnly) ChampagneGold.copy(alpha = 0.2f) else GlassSurfaceElevated,
                            border = BorderStroke(1.dp, if (filterKvkkOnly) ChampagneGold else GlassBorderSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { filterKvkkOnly = !filterKvkkOnly }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (filterKvkkOnly) "KVKK Onaylı ✓" else "Tüm Kayıtlar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (filterKvkkOnly) ChampagneGoldBright else PlatinumBright
                                )
                            }
                        }
                        StatusPill(text = sortMode.labelTr, color = OpticalSapphire)
                    }
                }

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
                            icon = Icons.Rounded.PersonAdd,
                            title = if (customers.isEmpty()) "Henüz Müşteri Yok" else "Sonuç Bulunamadı",
                            message = if (customers.isEmpty()) {
                                "İlk müşteri kaydınızı oluşturun; telefon numaraları cihazda AES-256-GCM ile şifrelenir."
                            } else {
                                "Arama veya filtre kriterlerine uygun kayıt bulunamadı."
                            },
                            actionLabel = "Yeni Müşteri Ekle",
                            onAction = onAddCustomer
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { customer ->
                            val sCount = sessionCountMap[customer.id] ?: 0
                            Glass3DCard(
                                cornerRadius = 18.dp,
                                onClick = { onOpenDetail(customer.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customer_card_${customer.id}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(ChampagneGold.copy(alpha = 0.14f))
                                            .border(1.dp, GlassBorderGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = customer.fullName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ChampagneGoldBright
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(customer.fullName, style = MaterialTheme.typography.titleMedium, color = PlatinumBright)
                                        Text(
                                            text = "${customer.customerCode} • Tel: ****${customer.phoneLastFour}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PlatinumMuted
                                        )
                                        if (customer.treatmentZones.isNotEmpty()) {
                                            Text(
                                                text = customer.treatmentZones.joinToString(", "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ChampagneGold
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusPill(text = "$sCount SEANS", color = OpticalSapphire)
                                        StatusPill(
                                            text = if (customer.kvkkApproved) "KVKK ✓" else "KVKK BEKLİYOR",
                                            color = if (customer.kvkkApproved) StatusReady else StatusWarning
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = onAddCustomer,
                containerColor = ChampagneGoldBright,
                contentColor = ObsidianBlack,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("fab_add_customer")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Yeni Müşteri Ekle")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerFormScreen(
    existing: CustomerUiModel?,
    onBack: () -> Unit,
    onSave: (fullName: String, phone: String, zones: List<String>, notes: String, kvkk: Boolean) -> Unit
) {
    var fullName by remember(existing) { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phonePlain ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.operatorNotes ?: "") }
    var kvkk by remember(existing) { mutableStateOf(existing?.kvkkApproved ?: false) }
    val selectedZones = remember(existing) {
        mutableStateListOf<String>().apply {
            if (existing != null) addAll(existing.treatmentZones)
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = if (existing == null) "Yeni Müşteri Ekle" else "Müşteri Düzenle",
                subtitle = existing?.customerCode ?: "Otomatik müşteri kodu atanır",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text("Ad Soyad *") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null, tint = ChampagneGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_fullname_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; validationError = null },
                    label = { Text("Telefon Numarası * (Şifrelenir)") },
                    placeholder = { Text("05XX XXX XX XX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_phone_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                SectionHeader(title = "İşlem Bölgeleri", trailing = "${selectedZones.size} seçili")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyZone.entries.forEach { zone ->
                        val active = selectedZones.contains(zone.labelTr)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) ChampagneGold.copy(alpha = 0.24f) else GlassSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) ChampagneGoldBright else GlassBorderSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    if (active) selectedZones.remove(zone.labelTr) else selectedZones.add(zone.labelTr)
                                }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = zone.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) ChampagneGoldBright else PlatinumBright
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Operatör Notları") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = PlatinumBright,
                        unfocusedTextColor = PlatinumBright
                    )
                )

                Glass3DCard(cornerRadius = 14.dp, contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = kvkk,
                            onCheckedChange = { kvkk = it },
                            colors = CheckboxDefaults.colors(checkedColor = StatusReady)
                        )
                        Text(
                            text = "KVKK kapsamında aydınlatma yapıldı ve müşteri verilerinin yerel cihazda şifreli saklanmasına onay alındı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumBright
                        )
                    }
                }

                if (validationError != null) {
                    Text(validationError ?: "", style = MaterialTheme.typography.bodySmall, color = StatusError)
                }

                GoldPrimaryButton(
                    text = if (existing == null) "Müşteriyi Kaydet" else "Değişiklikleri Kaydet",
                    testTag = "customer_save_button",
                    onClick = {
                        if (fullName.trim().length < 2) {
                            validationError = "Lütfen geçerli bir ad soyad girin."
                            return@GoldPrimaryButton
                        }
                        if (phone.filter { it.isDigit() }.length < 7) {
                            validationError = "Lütfen geçerli bir telefon numarası girin."
                            return@GoldPrimaryButton
                        }
                        onSave(fullName, phone, selectedZones.toList(), notes, kvkk)
                    }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun CustomerDetailScreen(
    customer: CustomerUiModel?,
    sessions: List<SessionEntity>,
    analyses: List<AnalysisRecordEntity>,
    reports: List<ReportEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onNewSession: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenReports: () -> Unit,
    onDeleteCustomer: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    ObsidianBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LuxuryTopBar(
                title = customer?.fullName ?: "Müşteri Detayı",
                subtitle = customer?.customerCode ?: "Kayıt bulunamadı",
                onBack = onBack,
                actions = {
                    if (customer != null) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassSurfaceElevated)
                                .border(1.dp, GlassBorderSubtle, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Edit, "Düzenle", tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(StatusError.copy(alpha = 0.14f))
                                .border(1.dp, StatusError.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Delete, "Sil", tint = StatusError)
                        }
                    }
                }
            )

            if (customer == null) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Person,
                        title = "Kayıt Bulunamadı",
                        message = "Müşteri kaydı silinmiş olabilir.",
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
                    Glass3DCard(goldAccent = true, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Müşteri Kimlik Kartı", style = MaterialTheme.typography.titleMedium, color = ChampagneGoldBright)
                            StatusPill(
                                text = if (customer.kvkkApproved) "KVKK ONAYLI" else "KVKK BEKLİYOR",
                                color = if (customer.kvkkApproved) StatusReady else StatusWarning
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailRow("Müşteri No", customer.customerCode)
                        DetailRow("Telefon", customer.phonePlain)
                        DetailRow("Kayıt Tarihi", FormatUtils.formatDate(customer.createdAt))
                        DetailRow(
                            "İşlem Bölgeleri",
                            customer.treatmentZones.ifEmpty { listOf("Seçilmedi") }.joinToString(", ")
                        )
                        if (customer.operatorNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Not: ${customer.operatorNotes}", style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Glass3DCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, onClick = onOpenSessions) {
                            Text(sessions.size.toString(), style = MaterialTheme.typography.headlineMedium, color = OpticalSapphire)
                            Text("Seans", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                        Glass3DCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp) {
                            Text(analyses.size.toString(), style = MaterialTheme.typography.headlineMedium, color = ChampagneGoldBright)
                            Text("Analiz", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                        Glass3DCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, onClick = onOpenReports) {
                            Text(reports.size.toString(), style = MaterialTheme.typography.headlineMedium, color = StatusReady)
                            Text("Rapor", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoldPrimaryButton(
                            text = "Yeni Seans",
                            icon = Icons.Rounded.EventNote,
                            onClick = onNewSession,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onOpenReports,
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Raporlar", color = PlatinumBright)
                        }
                    }

                    SectionHeader(title = "Seans Geçmişi", trailing = "${sessions.size} seans")
                    if (sessions.isEmpty()) {
                        Text("Bu müşteriye ait henüz seans kaydı yok.", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    } else {
                        sessions.forEach { s ->
                            Glass3DCard(cornerRadius = 14.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Seans #${s.sessionNumber} • ${s.bodyZone}", style = MaterialTheme.typography.titleSmall, color = PlatinumBright)
                                    Text(FormatUtils.formatDate(s.sessionDate), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                }
                                Text("Operatör: ${s.operatorName}", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                                if (s.operatorDescription.isNotBlank()) {
                                    Text(s.operatorDescription, style = MaterialTheme.typography.bodySmall, color = PlatinumBright)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Müşteri Kaydını Sil") },
            text = { Text("Bu işlem müşteriyi ve bağlı seans geçmişini kalıcı olarak siler. Onaylıyor musunuz?") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDeleteCustomer() }) {
                    Text("Kalıcı Sil", color = StatusError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
    }
}
