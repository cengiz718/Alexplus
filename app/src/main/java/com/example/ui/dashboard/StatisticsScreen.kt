package com.example.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.data.models.AnalysisRecordEntity
import com.example.data.models.SessionEntity
import com.example.ui.DashboardStats
import com.example.ui.components.Glass3DCard
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusReady

@Composable
fun StatisticsScreen(
    stats: DashboardStats,
    sessions: List<SessionEntity>,
    analyses: List<AnalysisRecordEntity>,
    onBack: () -> Unit
) {
    val zoneDistribution = remember(sessions) {
        sessions.groupingBy { it.bodyZone }.eachCount().entries.sortedByDescending { it.value }.take(6)
    }
    val avgSharpness = remember(analyses) {
        if (analyses.isEmpty()) 0 else analyses.map { it.sharpnessScore }.average().toInt()
    }
    val avgBrightness = remember(analyses) {
        if (analyses.isEmpty()) 0 else analyses.map { it.brightnessScore }.average().toInt()
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "İstatistikler",
                subtitle = "Gerçek yerel Room veritabanı özeti",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Glass3DCard(goldAccent = true, modifier = Modifier.weight(1f)) {
                        Text(stats.totalCustomers.toString(), style = MaterialTheme.typography.headlineLarge, color = ChampagneGoldBright)
                        Text("Toplam Müşteri", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    }
                    Glass3DCard(modifier = Modifier.weight(1f)) {
                        Text(stats.totalSessions.toString(), style = MaterialTheme.typography.headlineLarge, color = OpticalSapphire)
                        Text("Toplam Seans", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Glass3DCard(modifier = Modifier.weight(1f)) {
                        Text(stats.totalAnalyses.toString(), style = MaterialTheme.typography.headlineLarge, color = StatusReady)
                        Text("Kalite Analizi", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    }
                    Glass3DCard(modifier = Modifier.weight(1f)) {
                        Text(stats.totalReports.toString(), style = MaterialTheme.typography.headlineLarge, color = ChampagneGold)
                        Text("PDF Raporu", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                    }
                }

                SectionHeader(title = "Bölge Bazlı Seans Dağılımı")
                Glass3DCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    if (zoneDistribution.isEmpty()) {
                        Text(
                            text = "Henüz seans kaydı olmadığı için grafik verisi bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlatinumMuted
                        )
                    } else {
                        val maxCount = zoneDistribution.maxOf { it.value }.coerceAtLeast(1)
                        zoneDistribution.forEach { (zone, count) ->
                            val frac = count.toFloat() / maxCount
                            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(zone, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                                    Text("$count seans", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldBright)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                                    drawRoundRect(
                                        color = PlatinumMuted.copy(alpha = 0.2f),
                                        size = size,
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                    drawRoundRect(
                                        color = ChampagneGold,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * frac, size.height),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }
                            }
                        }
                    }
                }

                SectionHeader(title = "Ortalama Görüntü Kalitesi")
                Glass3DCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column {
                            Text("%$avgSharpness", style = MaterialTheme.typography.headlineMedium, color = StatusReady)
                            Text("Ort. Netlik", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                        Column {
                            Text("%$avgBrightness", style = MaterialTheme.typography.headlineMedium, color = ChampagneGoldBright)
                            Text("Ort. Aydınlatma", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
