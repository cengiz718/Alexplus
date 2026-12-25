package com.example.ui.dashboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.models.AppNotificationEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.Glass3DCard
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusWarning
import com.example.utils.FormatUtils

@Composable
fun NotificationsScreen(
    notifications: List<AppNotificationEntity>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "Bildirim Merkezi",
                subtitle = "Sistem, güvenlik ve rapor uyarıları",
                onBack = onBack,
                actions = {
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = onMarkAllRead) {
                            Text("Okundu", color = ChampagneGold)
                        }
                    }
                }
            )

            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.NotificationsNone,
                        title = "Bildirim Yok",
                        message = "Yeni sistem veya güvenlik bildirimleri burada görünür."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val color = when (item.severity) {
                            "READY" -> StatusReady
                            "WARNING" -> StatusWarning
                            else -> OpticalSapphire
                        }
                        Glass3DCard(goldAccent = !item.isRead, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = item.category, color = color)
                                Text(FormatUtils.formatDateTime(item.createdAt), style = MaterialTheme.typography.labelSmall, color = PlatinumMuted)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = PlatinumBright)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.message, style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            TextButton(onClick = onClearAll) {
                                Text("Tüm Bildirimleri Temizle", color = StatusWarning)
                            }
                        }
                    }
                }
            }
        }
    }
}
